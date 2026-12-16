import { CreditRequest, CreditRequestStatus } from '../credit-requests/credit-request.model';

export type CreditRequestDecision = Extract<CreditRequestStatus, 'ACCEPTED' | 'REFUSED'>;

export interface CreditRequestStatistics {
  from: string;
  to: string;
  pendingCount: number;
  acceptedCount: number;
  refusedCount: number;
  averageDecisionTimeSeconds: number;
}

export interface DecideCreditRequest {
  decision: CreditRequestDecision;
  reason?: string;
}

export type AdvisorCreditRequest = CreditRequest;
