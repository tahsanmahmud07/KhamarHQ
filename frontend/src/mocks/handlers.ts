import { http, HttpResponse } from 'msw';
import type {
  AddHealthRecordRequest,
  AnimalDetailDto,
  AssistantAskRequest,
  CreateAnimalRequest,
  CreateFarmRequest,
  CreateTransactionRequest,
  FarmDto,
  HealthAdviceRequest,
  Language,
  LanguageUpdateRequest,
  LoginRequest,
  LogWeightRequest,
  MetaOptionsDto,
  QurbaniTargetRequest,
  RegisterRequest,
  RoadmapRequest,
  RoiRequest,
  TaskDto,
  TransactionDto,
  UserDto,
} from '../api/types';

function ok<T>(data: T, status = 200) {
  return HttpResponse.json({ data, error: null }, { status });
}

function fail(code: string, message: string, status: number, data: unknown = null) {
  return HttpResponse.json({ data, error: { code, message } }, { status });
}

function isoOffset(days: number): string {
  const d = new Date();
  d.setUTCDate(d.getUTCDate() + days);
  return d.toISOString().slice(0, 10);
}

interface MockState {
  user: UserDto;
  token: string;
  farms: FarmDto[];
  animals: Record<string, AnimalDetailDto[]>;
  tasks: Record<string, TaskDto[]>;
  transactions: Record<string, TransactionDto[]>;
}

function createInitialState(): MockState {
  const farmId = 'farm-demo-1';
  const cowId = 'animal-cow-1';
  const goatId = 'animal-goat-1';

  return {
    user: {
      id: 'user-demo-1',
      name: 'Demo Farmer',
      email: 'demo@khamar.local',
      language: 'EN',
      farmIds: [farmId],
    },
    token: 'mock-session-token',
    farms: [
      {
        id: farmId,
        ownerId: 'user-demo-1',
        name: 'Shobuj Bangla Dairy',
        goal: 'DAIRY',
        budget: 250000,
        animalCount: 2,
        taskCount: 5,
        transactionCount: 3,
      },
    ],
    animals: {
      [farmId]: [
        {
          id: cowId,
          name: 'Lali',
          species: 'COW',
          goal: 'DAIRY',
          ageMonths: 24,
          weightKg: 286.5,
          acquiredOn: isoOffset(-30),
          weightHistory: [
            { date: isoOffset(-30), kg: 274 },
            { date: isoOffset(-15), kg: 280 },
            { date: isoOffset(0), kg: 286.5 },
          ],
          healthRecords: [
            {
              symptom: 'fever',
              date: isoOffset(-10),
              severity: 'MODERATE',
              note: 'Observed and kept in shade with clean water',
            },
          ],
          careSchedule: [
            {
              vaccineName: 'vaccine.fmd',
              label: 'Foot and Mouth Disease (FMD) vaccination',
              type: 'VACCINE',
              dueAtAgeMonths: 4,
              repeatEveryMonths: 6,
            },
            {
              vaccineName: 'deworming.routine',
              label: 'Routine deworming check with veterinarian',
              type: 'DEWORMING',
              dueAtAgeMonths: 3,
              repeatEveryMonths: 4,
            },
          ],
        },
        {
          id: goatId,
          name: 'Moti',
          species: 'GOAT',
          goal: 'GOAT_MEAT',
          ageMonths: 10,
          weightKg: 23.4,
          acquiredOn: isoOffset(-20),
          weightHistory: [
            { date: isoOffset(-20), kg: 21.5 },
            { date: isoOffset(0), kg: 23.4 },
          ],
          healthRecords: [],
          careSchedule: [
            {
              vaccineName: 'vaccine.ppr',
              label: 'PPR vaccination',
              type: 'VACCINE',
              dueAtAgeMonths: 4,
              repeatEveryMonths: 12,
            },
          ],
        },
      ],
    },
    tasks: {
      [farmId]: [
        {
          id: 'task-1',
          titleKey: 'roadmap.step.plan-budget',
          title: 'Review your startup budget and keep an emergency reserve',
          dueDate: isoOffset(0),
          done: false,
          animalId: null,
          type: 'ROADMAP',
        },
        {
          id: 'task-2',
          titleKey: 'task.weigh',
          title: 'Weigh the animal and record its weight',
          dueDate: isoOffset(1),
          done: false,
          animalId: cowId,
          type: 'WEIGH',
        },
        {
          id: 'task-3',
          titleKey: 'roadmap.step.prepare-shed',
          title: 'Prepare a clean, dry, well-ventilated shed with proper drainage',
          dueDate: isoOffset(3),
          done: false,
          animalId: null,
          type: 'ROADMAP',
        },
        {
          id: 'task-4',
          titleKey: 'vaccine.fmd',
          title: 'Foot and Mouth Disease (FMD) vaccination',
          dueDate: isoOffset(-2),
          done: false,
          animalId: cowId,
          type: 'VACCINE',
        },
        {
          id: 'task-5',
          titleKey: 'roadmap.step.arrange-water',
          title: 'Arrange clean, fresh drinking water and feeding troughs',
          dueDate: isoOffset(5),
          done: true,
          animalId: null,
          type: 'ROADMAP',
        },
      ],
    },
    transactions: {
      [farmId]: [
        {
          id: 'tx-1',
          amount: 120000,
          type: 'EXPENSE',
          category: 'PURCHASE',
          date: isoOffset(-30),
          animalId: cowId,
          note: 'Dairy cow purchase',
        },
        {
          id: 'tx-2',
          amount: 8500,
          type: 'EXPENSE',
          category: 'FEED',
          date: isoOffset(-7),
          animalId: null,
          note: 'Fodder and concentrate',
        },
        {
          id: 'tx-3',
          amount: 24000,
          type: 'INCOME',
          category: 'MILK_SALE',
          date: isoOffset(0),
          animalId: cowId,
          note: 'Monthly milk sales',
        },
      ],
    },
  };
}

let state = createInitialState();

export function resetMockState(): void {
  state = createInitialState();
}

function buildMetaOptions(lang: Language): MetaOptionsDto {
  const isBn = lang === 'BN';
  return {
    goals: ['DAIRY', 'BEEF', 'QURBANI', 'GOAT_MEAT'],
    species: ['COW', 'GOAT', 'SHEEP'],
    categories: [
      'PURCHASE',
      'FEED',
      'MEDICINE',
      'VACCINE',
      'LABOR',
      'SHED',
      'EQUIPMENT',
      'SALE',
      'MILK_SALE',
      'OTHER',
    ],
    severities: ['MILD', 'MODERATE', 'EMERGENCY'],
    languages: ['EN', 'BN'],
    transactionTypes: ['EXPENSE', 'INCOME'],
    taskTypes: ['ROADMAP', 'VACCINE', 'FEED', 'WEIGH', 'HEALTH', 'OTHER'],
    doseTypes: ['VACCINE', 'DEWORMING', 'BREEDING_CHECK'],
    symptoms: {
      COW: [
        { key: 'fever', label: isBn ? 'জ্বর বা শরীর গরম' : 'Fever or warm body' },
        { key: 'not-eating', label: isBn ? 'খাবার না খাওয়া' : 'Loss of appetite / not eating' },
        { key: 'diarrhea', label: isBn ? 'পাতলা পায়খানা' : 'Watery diarrhea' },
        { key: 'bloating', label: isBn ? 'পেট ফাঁপা' : 'Swollen left belly (bloating)' },
        { key: 'difficulty-breathing', label: isBn ? 'শ্বাসকষ্ট' : 'Difficulty breathing' },
        { key: 'reduced-milk', label: isBn ? 'দুধ কমে যাওয়া' : 'Sudden drop in milk' },
      ],
      GOAT: [
        { key: 'fever', label: isBn ? 'জ্বর বা শরীর গরম' : 'Fever or warm body' },
        { key: 'not-eating', label: isBn ? 'খাবার না খাওয়া' : 'Loss of appetite / not eating' },
        { key: 'diarrhea', label: isBn ? 'পাতলা পায়খানা' : 'Watery diarrhea' },
        { key: 'bloating', label: isBn ? 'পেট ফাঁপা' : 'Swollen left belly (bloating)' },
        { key: 'coughing', label: isBn ? 'কাশি হওয়া' : 'Coughing' },
      ],
    },
  };
}

function requireAuthHeader(request: Request) {
  const auth = request.headers.get('Authorization');
  if (!auth || !auth.startsWith('Bearer ')) {
    return fail('UNAUTHORIZED', 'Authentication is required.', 401);
  }
  return null;
}

export const handlers = [
  http.get('*/api/v1/health', () => ok({ status: 'ok' })),

  http.post('*/api/v1/auth/register', async ({ request }) => {
    const body = (await request.json()) as RegisterRequest;
    if (!body.password || body.password.length < 8) {
      return fail('INVALID_INPUT', 'Password must be at least 8 characters.', 400);
    }
    state.user = {
      ...state.user,
      name: body.name.trim(),
      email: body.email.trim().toLowerCase(),
    };
    return ok({ token: state.token, user: state.user }, 201);
  }),

  http.post('*/api/v1/auth/login', async ({ request }) => {
    const body = (await request.json()) as LoginRequest;
    if (!body.email || !body.password || body.password.length < 8) {
      return fail('UNAUTHORIZED', 'Invalid e-mail or password.', 401);
    }
    return ok({ token: state.token, user: state.user });
  }),

  http.get('*/api/v1/me', ({ request }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    return ok(state.user);
  }),

  http.patch('*/api/v1/me/language', async ({ request }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    const body = (await request.json()) as LanguageUpdateRequest;
    state.user = { ...state.user, language: body.language };
    return ok(state.user);
  }),

  http.get('*/api/v1/meta/options', ({ request }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    const url = new URL(request.url);
    const lang = (url.searchParams.get('language') as Language | null) ?? state.user.language;
    return ok(buildMetaOptions(lang));
  }),

  http.get('*/api/v1/farms', ({ request }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    return ok(state.farms);
  }),

  http.post('*/api/v1/farms', async ({ request }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    const body = (await request.json()) as CreateFarmRequest;
    const id = `farm-${Date.now()}`;
    const farm: FarmDto = {
      id,
      ownerId: state.user.id,
      name: body.name,
      goal: body.goal,
      budget: body.budget,
      animalCount: 0,
      taskCount: 0,
      transactionCount: 0,
    };
    state.farms = [...state.farms, farm];
    state.animals[id] = [];
    state.tasks[id] = [];
    state.transactions[id] = [];
    state.user = { ...state.user, farmIds: [...state.user.farmIds, id] };
    return ok(farm, 201);
  }),

  http.get('*/api/v1/farms/:farmId', ({ request, params }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    const farm = state.farms.find((f) => f.id === params.farmId);
    return farm ? ok(farm) : fail('NOT_FOUND', 'Farm not found', 404);
  }),

  http.get('*/api/v1/farms/:farmId/dashboard', ({ request, params }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    const farmId = String(params.farmId);
    const animals = state.animals[farmId] ?? [];
    const tasks = state.tasks[farmId] ?? [];
    const txs = state.transactions[farmId] ?? [];
    const today = isoOffset(0);
    const animalsBySpecies: Record<string, number> = {};
    for (const a of animals) {
      animalsBySpecies[a.species] = (animalsBySpecies[a.species] ?? 0) + 1;
    }
    const totalIncome = txs.filter((t) => t.type === 'INCOME').reduce((s, t) => s + t.amount, 0);
    const totalExpense = txs.filter((t) => t.type === 'EXPENSE').reduce((s, t) => s + t.amount, 0);
    return ok({
      animalsBySpecies,
      openTasks: tasks.filter((t) => !t.done).length,
      overdueTasks: tasks.filter((t) => !t.done && t.dueDate < today).length,
      totalExpense,
      totalIncome,
      profit: totalIncome - totalExpense,
    });
  }),

  http.post('*/api/v1/farms/:farmId/roadmap', async ({ request, params }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    const farmId = String(params.farmId);
    const body = (await request.json()) as RoadmapRequest;
    if (body.budget < 30000) {
      return fail('INVALID_INPUT', 'Budget is below minimum for this goal.', 400);
    }
    const start = body.startDate ?? isoOffset(0);
    const addDays = (base: string, offset: number) => {
      const d = new Date(`${base}T00:00:00Z`);
      d.setUTCDate(d.getUTCDate() + offset);
      return d.toISOString().slice(0, 10);
    };
    const newSteps: TaskDto[] = [
      {
        id: `rm-${Date.now()}-1`,
        titleKey: 'roadmap.step.plan-budget',
        title: 'Review your startup budget and keep an emergency reserve',
        dueDate: addDays(start, 0),
        done: false,
        animalId: null,
        type: 'ROADMAP',
      },
      {
        id: `rm-${Date.now()}-2`,
        titleKey: 'roadmap.step.prepare-shed',
        title: 'Prepare a clean, dry, well-ventilated shed with proper drainage',
        dueDate: addDays(start, 3),
        done: false,
        animalId: null,
        type: 'ROADMAP',
      },
      {
        id: `rm-${Date.now()}-3`,
        titleKey: 'roadmap.step.buy-animal',
        title: 'Inspect and purchase healthy animals from a trusted source',
        dueDate: addDays(start, 10),
        done: false,
        animalId: null,
        type: 'ROADMAP',
      },
      {
        id: `rm-${Date.now()}-4`,
        titleKey: 'roadmap.step.first-vaccination',
        title: 'Arrange the initial vaccination schedule with a veterinarian',
        dueDate: addDays(start, 14),
        done: false,
        animalId: null,
        type: 'ROADMAP',
      },
    ];
    const kept = (state.tasks[farmId] ?? []).filter((t) => t.done || t.type !== 'ROADMAP');
    state.tasks[farmId] = [...kept, ...newSteps];
    return ok(newSteps);
  }),

  http.post('*/api/v1/calculators/roi', async ({ request }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    const b = (await request.json()) as RoiRequest;
    const horizon = b.horizonMonths ?? 12;
    const totalInvestment = b.purchase + b.shed + b.equipment + b.otherSetup;
    const monthlyCost = b.feed + b.labor + b.medicine + b.other;
    const monthlyRevenue = b.expectedUnits * b.pricePerUnit;
    const net = monthlyRevenue - monthlyCost;
    const breakEvenMonths = net > 0 ? Math.ceil(totalInvestment / net) : null;
    const totalRevenue = monthlyRevenue * horizon;
    const totalCost = totalInvestment + monthlyCost * horizon;
    if (totalCost <= 0) {
      return fail('INVALID_INPUT', 'Total cost must be greater than zero.', 400);
    }
    const roiPercent = Number((((totalRevenue - totalCost) / totalCost) * 100).toFixed(2));
    return ok({ totalInvestment, monthlyCost, monthlyRevenue, breakEvenMonths, roiPercent });
  }),

  http.get('*/api/v1/farms/:farmId/animals', ({ request, params }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    return ok(state.animals[String(params.farmId)] ?? []);
  }),

  http.post('*/api/v1/farms/:farmId/animals', async ({ request, params }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    const farmId = String(params.farmId);
    const body = (await request.json()) as CreateAnimalRequest;
    if (body.species === 'SHEEP') {
      return fail('UNSUPPORTED_SPECIES', 'Sheep is not supported yet.', 422);
    }
    const acquiredOn = body.acquiredOn ?? isoOffset(0);
    const created: AnimalDetailDto = {
      id: `animal-${Date.now()}`,
      name: body.name,
      species: body.species,
      goal: body.goal,
      ageMonths: body.ageMonths,
      weightKg: body.weightKg,
      acquiredOn,
      weightHistory: [{ date: acquiredOn, kg: body.weightKg }],
      healthRecords: [],
      careSchedule: [
        {
          vaccineName: body.species === 'COW' ? 'vaccine.fmd' : 'vaccine.ppr',
          label: body.species === 'COW' ? 'FMD vaccination' : 'PPR vaccination',
          type: 'VACCINE',
          dueAtAgeMonths: 4,
          repeatEveryMonths: 6,
        },
      ],
    };
    state.animals[farmId] = [...(state.animals[farmId] ?? []), created];
    return ok(created, 201);
  }),

  http.get('*/api/v1/farms/:farmId/animals/:animalId', ({ request, params }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    const animal = (state.animals[String(params.farmId)] ?? []).find(
      (a) => a.id === params.animalId,
    );
    return animal ? ok(animal) : fail('NOT_FOUND', 'Animal not found', 404);
  }),

  http.post('*/api/v1/farms/:farmId/animals/:animalId/weights', async ({ request, params }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    const body = (await request.json()) as LogWeightRequest;
    const animal = (state.animals[String(params.farmId)] ?? []).find(
      (a) => a.id === params.animalId,
    );
    if (!animal) return fail('NOT_FOUND', 'Animal not found', 404);
    const entry = { date: body.date ?? isoOffset(0), kg: body.kg };
    animal.weightHistory = [...animal.weightHistory, entry].sort((a, b) =>
      a.date.localeCompare(b.date),
    );
    animal.weightKg = animal.weightHistory[animal.weightHistory.length - 1].kg;
    return ok(animal, 201);
  }),

  http.post('*/api/v1/farms/:farmId/animals/:animalId/health-records', async ({ request, params }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    const body = (await request.json()) as AddHealthRecordRequest;
    const animal = (state.animals[String(params.farmId)] ?? []).find(
      (a) => a.id === params.animalId,
    );
    if (!animal) return fail('NOT_FOUND', 'Animal not found', 404);
    const rec = {
      symptom: body.symptom,
      date: body.date ?? isoOffset(0),
      severity: body.severity,
      note: body.note ?? null,
    };
    animal.healthRecords = [...animal.healthRecords, rec];
    return ok(rec, 201);
  }),

  http.get('*/api/v1/farms/:farmId/animals/:animalId/feed-plan', ({ request, params }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    const animal = (state.animals[String(params.farmId)] ?? []).find(
      (a) => a.id === params.animalId,
    );
    if (!animal) return fail('NOT_FOUND', 'Animal not found', 404);
    if (animal.species === 'COW') {
      const dm = (animal.weightKg * 3.0) / 100;
      const grass = Number((dm * 0.5).toFixed(2));
      const straw = Number((dm * 0.25).toFixed(2));
      const conc = Number((dm * 0.25).toFixed(2));
      return ok({
        items: [
          { feedKey: 'feed.green-grass', feedName: 'Green grass', kgPerDay: grass },
          { feedKey: 'feed.straw', feedName: 'Dry straw', kgPerDay: straw },
          { feedKey: 'feed.concentrate', feedName: 'Concentrate mix', kgPerDay: conc },
        ],
        dailyCost: Number((grass * 4 + straw * 8 + conc * 50).toFixed(2)),
      });
    }
    const dm = (animal.weightKg * 4.0) / 100;
    const leaves = Number((dm * 0.4).toFixed(2));
    const grass = Number((dm * 0.35).toFixed(2));
    const conc = Number((dm * 0.25).toFixed(2));
    return ok({
      items: [
        { feedKey: 'feed.green-leaves', feedName: 'Green tree leaves', kgPerDay: leaves },
        { feedKey: 'feed.green-grass', feedName: 'Green grass', kgPerDay: grass },
        { feedKey: 'feed.concentrate', feedName: 'Concentrate mix', kgPerDay: conc },
      ],
      dailyCost: Number((leaves * 3 + grass * 4 + conc * 50).toFixed(2)),
    });
  }),

  http.post('*/api/v1/farms/:farmId/animals/:animalId/qurbani-target', async ({ request, params }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    const body = (await request.json()) as QurbaniTargetRequest;
    const animal = (state.animals[String(params.farmId)] ?? []).find(
      (a) => a.id === params.animalId,
    );
    if (!animal) return fail('NOT_FOUND', 'Animal not found', 404);
    const todayMs = Date.parse(`${isoOffset(0)}T00:00:00Z`);
    const targetMs = Date.parse(`${body.targetDate}T00:00:00Z`);
    const daysLeft = Math.round((targetMs - todayMs) / 86_400_000);
    if (daysLeft <= 0 || body.targetKg <= animal.weightKg) {
      return fail('INVALID_INPUT', 'Target date must be in the future and target weight higher.', 400);
    }
    const requiredDailyGainKg = Number(((body.targetKg - animal.weightKg) / daysLeft).toFixed(2));
    const maxGain = animal.species === 'COW' ? 0.8 : 0.1;
    return ok({ daysLeft, requiredDailyGainKg, realistic: requiredDailyGainKg <= maxGain });
  }),

  http.get('*/api/v1/farms/:farmId/tasks', ({ request, params }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    const farmId = String(params.farmId);
    const filter = new URL(request.url).searchParams.get('filter') ?? 'all';
    const tasks = state.tasks[farmId] ?? [];
    const today = isoOffset(0);
    const tomorrow = isoOffset(1);
    const weekEnd = isoOffset(6);
    if (filter === 'week') {
      return ok(tasks.filter((t) => !t.done && t.dueDate >= today && t.dueDate <= weekEnd));
    }
    if (filter === 'overdue') {
      return ok(tasks.filter((t) => !t.done && t.dueDate < today));
    }
    if (filter === 'reminders') {
      return ok(tasks.filter((t) => !t.done && (t.dueDate === today || t.dueDate === tomorrow)));
    }
    return ok(tasks);
  }),

  http.post('*/api/v1/farms/:farmId/tasks/:taskId/complete', ({ request, params }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    const task = (state.tasks[String(params.farmId)] ?? []).find((t) => t.id === params.taskId);
    if (!task) return fail('NOT_FOUND', 'Task not found', 404);
    task.done = true;
    return ok(task);
  }),

  http.get('*/api/v1/farms/:farmId/transactions', ({ request, params }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    return ok(state.transactions[String(params.farmId)] ?? []);
  }),

  http.post('*/api/v1/farms/:farmId/transactions', async ({ request, params }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    const farmId = String(params.farmId);
    const body = (await request.json()) as CreateTransactionRequest;
    const tx: TransactionDto = {
      id: `tx-${Date.now()}`,
      amount: body.amount,
      type: body.type,
      category: body.category,
      date: body.date ?? isoOffset(0),
      animalId: body.animalId ?? null,
      note: body.note ?? null,
    };
    state.transactions[farmId] = [tx, ...(state.transactions[farmId] ?? [])];
    return ok(tx, 201);
  }),

  http.get('*/api/v1/farms/:farmId/finance/summary', ({ request, params }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    const farmId = String(params.farmId);
    const txs = state.transactions[farmId] ?? [];
    const animals = state.animals[farmId] ?? [];
    const totalIncome = txs.filter((t) => t.type === 'INCOME').reduce((s, t) => s + t.amount, 0);
    const totalExpense = txs.filter((t) => t.type === 'EXPENSE').reduce((s, t) => s + t.amount, 0);
    const expenseByCategory: Record<string, number> = {};
    for (const tx of txs) {
      if (tx.type === 'EXPENSE') {
        expenseByCategory[tx.category] = (expenseByCategory[tx.category] ?? 0) + tx.amount;
      }
    }
    const profitByAnimal: Record<string, number> = {};
    for (const a of animals) {
      profitByAnimal[a.id] = txs
        .filter((t) => t.animalId === a.id)
        .reduce((s, t) => s + (t.type === 'INCOME' ? t.amount : -t.amount), 0);
    }
    return ok({
      totalIncome,
      totalExpense,
      profit: totalIncome - totalExpense,
      expenseByCategory,
      profitByAnimal,
    });
  }),

  http.post('*/api/v1/health/advice', async ({ request }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    const body = (await request.json()) as HealthAdviceRequest;
    const redFlags = new Set(['bloating', 'bloody-diarrhea', 'difficulty-breathing', 'convulsions']);
    const isEmergency = body.symptoms.some((s) => redFlags.has(s.toLowerCase()));
    const isBn = body.language === 'BN';
    return ok({
      matchedSymptoms: body.symptoms,
      possibleIssues: isEmergency
        ? [isBn ? 'সম্ভাব্য জরুরি হজম বা শ্বাসযন্ত্রের সমস্যা' : 'Possible urgent digestive or respiratory issue']
        : [isBn ? 'সম্ভাব্য সাধারণ সংক্রমণ বা পুষ্টির ঘাটতি' : 'Possible general infection or digestive upset'],
      firstAidSteps: isEmergency
        ? [
            isBn ? 'অবিলম্বে নিবন্ধিত পশুচিকিৎসকের সহায়তা নিন' : 'Seek urgent help from a registered veterinarian immediately',
            isBn ? 'দানাদার খাবার বন্ধ করুন এবং পরিষ্কার পানি দিন' : 'Remove concentrate feed and keep the animal calm in shade',
          ]
        : [
            isBn ? 'পশুটিকে আলাদা ও ছায়াযুক্ত স্থানে রাখুন' : 'Keep the animal separated in a cool, shaded place',
            isBn ? 'নিজে থেকে যাচাইহীন ওষুধ দেবেন না' : 'Do not give unverified medicines on your own',
          ],
      severity: isEmergency ? 'EMERGENCY' : 'MODERATE',
      callVetNow: isEmergency,
      vetContactHint: isBn
        ? 'নিকটস্থ উপজেলা প্রাণিসম্পদ অফিসে যোগাযোগ করুন।'
        : 'Contact your nearest Upazila Livestock Office or registered veterinarian.',
      aiExplanation: isBn
        ? 'পরিষ্কার পানি ও বাতাস চলাচল নিশ্চিত করুন এবং পশুচিকিৎসকের পরামর্শ নিন।'
        : 'Ensure clean water, ventilation, and close observation until a veterinarian checks the animal.',
      disclaimer: isBn
        ? 'এটি সাধারণ পরামর্শ, রোগ নির্ণয় নয়। পশুচিকিৎসকের পরামর্শ নিন।'
        : 'This is general guidance, not a diagnosis. Consult a veterinarian.',
    });
  }),

  http.post('*/api/v1/farms/:farmId/assistant/ask', async ({ request }) => {
    const err = requireAuthHeader(request);
    if (err) return err;
    const body = (await request.json()) as AssistantAskRequest;
    const isBn = body.language === 'BN';
    return ok({
      answer: isBn
        ? '[অফলাইন ডেমো উত্তর] গোয়ালঘর পরিষ্কার ও শুকনো রাখুন, পর্যাপ্ত পরিষ্কার পানি দিন এবং নিয়মিত ওজন ও টিকার সূচি অনুসরণ করুন।'
        : '[Offline demo answer] Keep the shed clean and dry, provide fresh drinking water at all times, and follow the feed plan and vaccination calendar.',
    });
  }),
];
