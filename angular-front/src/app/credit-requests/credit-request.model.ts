export type CreditRequestStatus = 'PENDING' | 'ACCEPTED' | 'REFUSED';
export type CreditRequestChannel = 'ANGULAR' | 'TELEGRAM';

export interface CreditRequest {
  reference: string;
  amount: number;
  duration: number;
  status: CreditRequestStatus;
  statusLabel: string;
  channel: CreditRequestChannel;
  submittedAt: string;
  decidedAt?: string | null;
  decisionReason?: string | null;
}

export interface CreateCreditRequest {
  amount: number;
  duration: number;
}
