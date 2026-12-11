import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { runtimeConfig } from '../config/runtime-config';
import { CreditNotification } from './credit-notification.model';

@Injectable({ providedIn: 'root' })
export class CreditNotificationsService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${runtimeConfig.apiBaseUrl}/NOTIFICATION-SERVICE/notifications`;

  findMine(): Observable<CreditNotification[]> {
    return this.http.get<CreditNotification[]>(this.apiUrl);
  }
}
