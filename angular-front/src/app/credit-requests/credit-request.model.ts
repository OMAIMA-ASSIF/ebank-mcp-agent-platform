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
}

export interface CreateCreditRequest {
  amount: number;
  duration: number;
}
