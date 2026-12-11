export type CreditDecision = 'ACCEPTED' | 'REFUSED';

export interface CreditNotification {
  eventId: string;
  reference: string;
  decision: CreditDecision;
  occurredAt: string;
}
