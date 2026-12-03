import { apiRequest } from './client';
import type {
  AddHealthRecordRequest,
  AnimalDetailDto,
  AnimalDto,
  AssistantAnswerDto,
  AssistantAskRequest,
  AuthResponse,
  CreateAnimalRequest,
  CreateFarmRequest,
  CreateTransactionRequest,
  DashboardDto,
  FarmDto,
  FatteningTargetDto,
  FeedPlanDto,
  FinanceSummaryDto,
  HealthAdviceDto,
  HealthAdviceRequest,
  HealthRecordDto,
  HealthStatusDto,
  Language,
  LanguageUpdateRequest,
  LoginRequest,
  LogWeightRequest,
  MetaOptionsDto,
  QurbaniTargetRequest,
  RegisterRequest,
  RoadmapRequest,
  RoiRequest,
  RoiResultDto,
  TaskDto,
  TaskFilter,
  TransactionDto,
  UserDto,
} from './types';

export const api = {
  getHealth: () => apiRequest<HealthStatusDto>('/health', { auth: false }),

  register: (body: RegisterRequest) =>
    apiRequest<AuthResponse>('/auth/register', { method: 'POST', body, auth: false }),

  login: (body: LoginRequest) =>
    apiRequest<AuthResponse>('/auth/login', { method: 'POST', body, auth: false }),

  getMe: () => apiRequest<UserDto>('/me'),

  updateLanguage: (body: LanguageUpdateRequest) =>
    apiRequest<UserDto>('/me/language', { method: 'PATCH', body }),

  createFarm: (body: CreateFarmRequest) =>
    apiRequest<FarmDto>('/farms', { method: 'POST', body }),

  listFarms: () => apiRequest<FarmDto[]>('/farms'),

  getFarm: (farmId: string) => apiRequest<FarmDto>(`/farms/${encodeURIComponent(farmId)}`),

  getDashboard: (farmId: string) =>
    apiRequest<DashboardDto>(`/farms/${encodeURIComponent(farmId)}/dashboard`),

  buildRoadmap: (farmId: string, body: RoadmapRequest) =>
    apiRequest<TaskDto[]>(`/farms/${encodeURIComponent(farmId)}/roadmap`, { method: 'POST', body }),

  calculateRoi: (body: RoiRequest) =>
    apiRequest<RoiResultDto>('/calculators/roi', { method: 'POST', body }),

  addAnimal: (farmId: string, body: CreateAnimalRequest) =>
    apiRequest<AnimalDto>(`/farms/${encodeURIComponent(farmId)}/animals`, { method: 'POST', body }),

  listAnimals: (farmId: string) =>
    apiRequest<AnimalDto[]>(`/farms/${encodeURIComponent(farmId)}/animals`),

  getAnimal: (farmId: string, animalId: string) =>
    apiRequest<AnimalDetailDto>(
      `/farms/${encodeURIComponent(farmId)}/animals/${encodeURIComponent(animalId)}`,
    ),

  logWeight: (farmId: string, animalId: string, body: LogWeightRequest) =>
    apiRequest<AnimalDetailDto>(
      `/farms/${encodeURIComponent(farmId)}/animals/${encodeURIComponent(animalId)}/weights`,
      { method: 'POST', body },
    ),

  addHealthRecord: (farmId: string, animalId: string, body: AddHealthRecordRequest) =>
    apiRequest<HealthRecordDto>(
      `/farms/${encodeURIComponent(farmId)}/animals/${encodeURIComponent(animalId)}/health-records`,
      { method: 'POST', body },
    ),

  getFeedPlan: (farmId: string, animalId: string) =>
    apiRequest<FeedPlanDto>(
      `/farms/${encodeURIComponent(farmId)}/animals/${encodeURIComponent(animalId)}/feed-plan`,
    ),

  calculateQurbaniTarget: (farmId: string, animalId: string, body: QurbaniTargetRequest) =>
    apiRequest<FatteningTargetDto>(
      `/farms/${encodeURIComponent(farmId)}/animals/${encodeURIComponent(animalId)}/qurbani-target`,
      { method: 'POST', body },
    ),

  listTasks: (farmId: string, filter: TaskFilter = 'all') =>
    apiRequest<TaskDto[]>(
      `/farms/${encodeURIComponent(farmId)}/tasks?filter=${encodeURIComponent(filter)}`,
    ),

  completeTask: (farmId: string, taskId: string) =>
    apiRequest<TaskDto>(
      `/farms/${encodeURIComponent(farmId)}/tasks/${encodeURIComponent(taskId)}/complete`,
      { method: 'POST', body: {} },
    ),

  addTransaction: (farmId: string, body: CreateTransactionRequest) =>
    apiRequest<TransactionDto>(`/farms/${encodeURIComponent(farmId)}/transactions`, {
      method: 'POST',
      body,
    }),

  listTransactions: (farmId: string) =>
    apiRequest<TransactionDto[]>(`/farms/${encodeURIComponent(farmId)}/transactions`),

  getFinanceSummary: (farmId: string) =>
    apiRequest<FinanceSummaryDto>(`/farms/${encodeURIComponent(farmId)}/finance/summary`),

  getHealthAdvice: (body: HealthAdviceRequest) =>
    apiRequest<HealthAdviceDto>('/health/advice', { method: 'POST', body }),

  askAssistant: (farmId: string, body: AssistantAskRequest) =>
    apiRequest<AssistantAnswerDto>(`/farms/${encodeURIComponent(farmId)}/assistant/ask`, {
      method: 'POST',
      body,
    }),

  getMetaOptions: (language?: Language) =>
    apiRequest<MetaOptionsDto>(
      language ? `/meta/options?language=${encodeURIComponent(language)}` : '/meta/options',
    ),
};
