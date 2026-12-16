import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { CreateCreditRequest, CreditRequest } from './credit-request.model';
import { runtimeConfig } from '../config/runtime-config';

export interface TelegramLinkCode {
  code: string;
  expiresAt: string;
}

@Injectable({ providedIn: 'root' })
export class CreditRequestsService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${runtimeConfig.apiBaseUrl}/CREDIT-SERVICE/credit-requests`;

  create(request: CreateCreditRequest): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(this.apiUrl, request);
  }

  findMine(): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(`${this.apiUrl}/mine`);
  }

  createTelegramLinkCode(): Observable<TelegramLinkCode> {
    return this.http.post<TelegramLinkCode>(`${this.apiUrl}/telegram-link`, {});
  }
}
