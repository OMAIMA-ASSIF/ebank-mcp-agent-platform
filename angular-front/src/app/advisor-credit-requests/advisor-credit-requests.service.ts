import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { runtimeConfig } from '../config/runtime-config';
import {
  AdvisorCreditRequest,
  CreditRequestStatistics,
  DecideCreditRequest,
} from './advisor-credit-request.model';

@Injectable({ providedIn: 'root' })
export class AdvisorCreditRequestsService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${runtimeConfig.apiBaseUrl}/CREDIT-SERVICE/advisor/credit-requests`;

  findAll(): Observable<AdvisorCreditRequest[]> {
    return this.http.get<AdvisorCreditRequest[]>(this.apiUrl);
  }

  getStatistics(from: string, to: string): Observable<CreditRequestStatistics> {
    return this.http.get<CreditRequestStatistics>(`${this.apiUrl}/statistics`, {
      params: { from, to },
    });
  }

  decide(reference: string, decision: DecideCreditRequest): Observable<AdvisorCreditRequest> {
    return this.http.post<AdvisorCreditRequest>(
      `${this.apiUrl}/${encodeURIComponent(reference)}/decision`,
      decision,
    );
  }
}
