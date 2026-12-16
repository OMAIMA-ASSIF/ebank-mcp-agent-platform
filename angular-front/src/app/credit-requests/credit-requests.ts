import { HttpErrorResponse } from '@angular/common/http';
import { CommonModule } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { CreditRequest, CreateCreditRequest } from './credit-request.model';
import { CreditNotification } from './credit-notification.model';
import { CreditNotificationsService } from './credit-notifications.service';
import { CreditRequestsService } from './credit-requests.service';

@Component({
  imports: [CommonModule, ReactiveFormsModule],
  selector: 'app-credit-requests',
  styleUrl: './credit-requests.css',
  templateUrl: './credit-requests.html',
})
export class CreditRequests implements OnInit {
  private readonly creditRequestsService = inject(CreditRequestsService);
  private readonly creditNotificationsService = inject(CreditNotificationsService);

  readonly form = new FormGroup({
    amount: new FormControl<number | null>(null, [Validators.required, Validators.min(0.01)]),
    duration: new FormControl<number | null>(null, [
      Validators.required,
      Validators.min(1),
      (control) => Number.isInteger(control.value) ? null : { integer: true },
    ]),
  });

  readonly requests = signal<CreditRequest[]>([]);
  readonly notifications = signal<CreditNotification[]>([]);
  readonly isLoading = signal(false);
  readonly isLoadingNotifications = signal(false);
  readonly isSubmitting = signal(false);
  readonly hasLoadedRequests = signal(false);
  readonly hasLoadedNotifications = signal(false);
  readonly successReference = signal<string | null>(null);
  readonly loadError = signal<string | null>(null);
  readonly notificationLoadError = signal<string | null>(null);
  readonly submitError = signal<string | null>(null);
  readonly telegramLinkCode = signal<string | null>(null);
  readonly telegramLinkExpiresAt = signal<string | null>(null);
  readonly telegramLinkError = signal<string | null>(null);
  readonly isCreatingTelegramLink = signal(false);

  ngOnInit(): void {
    this.loadRequests();
    this.loadNotifications();
  }

  submit(): void {
    this.successReference.set(null);
    this.submitError.set(null);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const amount = this.form.controls.amount.value;
    const duration = this.form.controls.duration.value;
    if (amount === null || duration === null) {
      return;
    }

    const request: CreateCreditRequest = { amount, duration };
    this.isSubmitting.set(true);
    this.creditRequestsService.create(request).subscribe({
      next: (created) => {
        this.isSubmitting.set(false);
        this.successReference.set(created.reference);
        this.form.reset();
        this.loadRequests();
      },
      error: (error: HttpErrorResponse) => {
        this.isSubmitting.set(false);
        this.submitError.set(this.getErrorMessage(error));
      },
    });
  }

  createTelegramLink(): void {
    this.telegramLinkError.set(null);
    this.telegramLinkCode.set(null);
    this.telegramLinkExpiresAt.set(null);
    this.isCreatingTelegramLink.set(true);

    this.creditRequestsService.createTelegramLinkCode().subscribe({
      next: (link) => {
        this.telegramLinkCode.set(link.code);
        this.telegramLinkExpiresAt.set(link.expiresAt);
        this.isCreatingTelegramLink.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.isCreatingTelegramLink.set(false);
        this.telegramLinkError.set(error.status === 409
          ? 'Un compte Telegram est déjà lié à votre compte.'
          : this.getErrorMessage(error));
      },
    });
  }

  private loadRequests(): void {
    this.isLoading.set(true);
    this.loadError.set(null);
    this.creditRequestsService.findMine().subscribe({
      next: (requests) => {
        this.requests.set(requests);
        this.isLoading.set(false);
        this.hasLoadedRequests.set(true);
      },
      error: (error: HttpErrorResponse) => {
        this.isLoading.set(false);
        this.hasLoadedRequests.set(true);
        this.loadError.set(this.getErrorMessage(error));
      },
    });
  }

  private loadNotifications(): void {
    this.isLoadingNotifications.set(true);
    this.notificationLoadError.set(null);
    this.creditNotificationsService.findMine().subscribe({
      next: (notifications) => {
        this.notifications.set(notifications);
        this.isLoadingNotifications.set(false);
        this.hasLoadedNotifications.set(true);
      },
      error: (error: HttpErrorResponse) => {
        this.isLoadingNotifications.set(false);
        this.hasLoadedNotifications.set(true);
        this.notificationLoadError.set(this.getErrorMessage(error));
      },
    });
  }

  private getErrorMessage(error: HttpErrorResponse): string {
    if (error.status === 401 || error.status === 403) {
      return 'Connectez-vous avec un compte client pour accéder à cet espace.';
    }
    return 'Une erreur est survenue. Vérifiez la connexion au service et réessayez.';
  }
}
