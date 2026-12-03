export type Language = 'EN' | 'BN';
export type Goal = 'DAIRY' | 'BEEF' | 'QURBANI' | 'GOAT_MEAT';
export type Species = 'COW' | 'GOAT' | 'SHEEP';
export type TransactionType = 'EXPENSE' | 'INCOME';
export type TransactionCategory =
  | 'PURCHASE'
  | 'FEED'
  | 'MEDICINE'
  | 'VACCINE'
  | 'LABOR'
  | 'SHED'
  | 'EQUIPMENT'
  | 'SALE'
  | 'MILK_SALE'
  | 'OTHER';
export type Severity = 'MILD' | 'MODERATE' | 'EMERGENCY';
export type TaskType = 'ROADMAP' | 'VACCINE' | 'FEED' | 'WEIGH' | 'HEALTH' | 'OTHER';
export type DoseType = 'VACCINE' | 'DEWORMING' | 'BREEDING_CHECK';
export type TaskFilter = 'week' | 'overdue' | 'reminders' | 'all';

export type ErrorCode =
  | 'INVALID_INPUT'
  | 'UNAUTHORIZED'
  | 'FORBIDDEN'
  | 'NOT_FOUND'
  | 'UNSUPPORTED_SPECIES'
  | 'AI_UNAVAILABLE'
  | 'TOO_MANY_ATTEMPTS'
  | 'INTERNAL'
  | 'NETWORK'
  | 'TIMEOUT';

export interface ApiError {
  code: ErrorCode;
  message: string;
}

export interface ApiEnvelope<T> {
  data: T | null;
  error: ApiError | null;
}

export interface HealthStatusDto {
  status: string;
}

export interface RegisterRequest {
  name: string;
  email: string;
  password: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface LanguageUpdateRequest {
  language: Language;
}

export interface UserDto {
  id: string;
  name: string;
  email: string;
  language: Language;
  farmIds: string[];
}

export interface AuthResponse {
  token: string;
  user: UserDto;
}

export interface CreateFarmRequest {
  name: string;
  goal: Goal;
  budget: number;
}

export interface FarmDto {
  id: string;
  ownerId: string;
  name: string;
  goal: Goal;
  budget: number;
  animalCount: number;
  taskCount: number;
  transactionCount: number;
}

export interface DashboardDto {
  animalsBySpecies: Record<string, number>;
  openTasks: number;
  overdueTasks: number;
  totalExpense: number;
  totalIncome: number;
  profit: number;
}

export interface RoadmapRequest {
  budget: number;
  startDate?: string | null;
}

export interface RoiRequest {
  purchase: number;
  shed: number;
  equipment: number;
  otherSetup: number;
  feed: number;
  labor: number;
  medicine: number;
  other: number;
  expectedUnits: number;
  pricePerUnit: number;
  horizonMonths?: number;
}

export interface RoiResultDto {
  totalInvestment: number;
  monthlyCost: number;
  monthlyRevenue: number;
  breakEvenMonths: number | null;
  roiPercent: number;
}

export interface CreateAnimalRequest {
  species: Species;
  name: string;
  ageMonths: number;
  weightKg: number;
  goal: Goal;
  acquiredOn?: string | null;
}

export interface AnimalDto {
  id: string;
  name: string;
  species: Species;
  goal: Goal;
  ageMonths: number;
  weightKg: number;
  acquiredOn: string;
}

export interface WeightEntryDto {
  date: string;
  kg: number;
}

export interface HealthRecordDto {
  symptom: string;
  date: string;
  severity: Severity;
  note: string | null;
}

export interface VaccineDoseDto {
  vaccineName: string;
  label: string;
  type: DoseType;
  dueAtAgeMonths: number;
  repeatEveryMonths: number | null;
}

export interface AnimalDetailDto extends AnimalDto {
  weightHistory: WeightEntryDto[];
  healthRecords: HealthRecordDto[];
  careSchedule: VaccineDoseDto[];
}

export interface LogWeightRequest {
  date?: string | null;
  kg: number;
}

export interface AddHealthRecordRequest {
  symptom: string;
  date?: string | null;
  severity: Severity;
  note?: string | null;
}

export interface FeedItemDto {
  feedKey: string;
  feedName: string;
  kgPerDay: number;
}

export interface FeedPlanDto {
  items: FeedItemDto[];
  dailyCost: number;
}

export interface QurbaniTargetRequest {
  targetKg: number;
  targetDate: string;
}

export interface FatteningTargetDto {
  daysLeft: number;
  requiredDailyGainKg: number;
  realistic: boolean;
}

export interface TaskDto {
  id: string;
  titleKey: string;
  title: string;
  dueDate: string;
  done: boolean;
  animalId: string | null;
  type: TaskType;
}

export interface CreateTransactionRequest {
  amount: number;
  type: TransactionType;
  category: TransactionCategory;
  date?: string | null;
  animalId?: string | null;
  note?: string | null;
}

export interface TransactionDto {
  id: string;
  amount: number;
  type: TransactionType;
  category: TransactionCategory;
  date: string;
  animalId: string | null;
  note: string | null;
}

export interface FinanceSummaryDto {
  totalIncome: number;
  totalExpense: number;
  profit: number;
  expenseByCategory: Record<string, number>;
  profitByAnimal: Record<string, number>;
}

export interface HealthAdviceRequest {
  species: Species;
  symptoms: string[];
  language?: Language | null;
}

export interface HealthAdviceDto {
  matchedSymptoms: string[];
  possibleIssues: string[];
  firstAidSteps: string[];
  severity: Severity;
  callVetNow: boolean;
  vetContactHint: string;
  aiExplanation: string | null;
  disclaimer: string;
}

export interface AssistantAskRequest {
  question: string;
  language?: Language | null;
}

export interface AssistantAnswerDto {
  answer: string;
}

export interface OptionItemDto {
  key: string;
  label: string;
}

export interface MetaOptionsDto {
  goals: Goal[];
  species: Species[];
  categories: TransactionCategory[];
  severities: Severity[];
  languages: Language[];
  transactionTypes: TransactionType[];
  taskTypes: TaskType[];
  doseTypes: DoseType[];
  symptoms: Record<string, OptionItemDto[]>;
}
