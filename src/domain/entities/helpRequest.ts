export interface HelpRequest {
  id: number;
  sessionId?: number;
  taskId?: number;
  itemId?: number;
  /** Optional section of the item the question is about; absent means the whole item. */
  segmentId?: number;
  question: string;
  answer?: string;
  answeredAt?: number;
  resolved: boolean;
  createdAt: number;
}
