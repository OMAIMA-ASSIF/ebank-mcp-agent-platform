import { HttpErrorResponse } from '@angular/common/http';
import { CommonModule } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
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

  requests: CreditRequest[] = [];
  notifications: CreditNotification[] = [];
  isLoading = false;
  isLoadingNotifications = false;
  isSubmitting = false;
  hasLoadedRequests = false;
  hasLoadedNotifications = false;
  successReference: string | null = null;
  loadError: string | null = null;
  notificationLoadError: string | null = null;
  submitError: string | null = null;
  telegramLinkCode: string | null = null;
  telegramLinkExpiresAt: string | null = null;
  telegramLinkError: string | null = null;
  isCreatingTelegramLink = false;

  ngOnInit(): void {
    this.loadRequests();
    this.loadNotifications();
  }

  submit(): void {
    this.successReference = null;
    this.submitError = null;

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
    this.isSubmitting = true;
    this.creditRequestsService.create(request).subscribe({
      next: (created) => {
        this.isSubmitting = false;
        this.successReference = created.reference;
        this.form.reset();
        this.loadRequests();
      },
      error: (error: HttpErrorResponse) => {
        this.isSubmitting = false;
        this.submitError = this.getErrorMessage(error);
      },
    });
  }

  createTelegramLink(): void {
    this.telegramLinkError = null;
    this.telegramLinkCode = null;
    this.telegramLinkExpiresAt = null;
    this.isCreatingTelegramLink = true;

    this.creditRequestsService.createTelegramLinkCode().subscribe({
      next: (link) => {
        this.telegramLinkCode = link.code;
        this.telegramLinkExpiresAt = link.expiresAt;
        this.isCreatingTelegramLink = false;
      },
      error: (error: HttpErrorResponse) => {
        this.isCreatingTelegramLink = false;
        this.telegramLinkError = error.status === 409
          ? 'Un compte Telegram est déjà lié à votre compte.'
          : this.getErrorMessage(error);
      },
    });
  }

  private loadRequests(): void {
    this.isLoading = true;
    this.loadError = null;
    this.creditRequestsService.findMine().subscribe({
      next: (requests) => {
        this.requests = requests;
        this.isLoading = false;
        this.hasLoadedRequests = true;
      },
      error: (error: HttpErrorResponse) => {
        this.isLoading = false;
        this.hasLoadedRequests = true;
        this.loadError = this.getErrorMessage(error);
      },
    });
  }

  private loadNotifications(): void {
    this.isLoadingNotifications = true;
    this.notificationLoadError = null;
    this.creditNotificationsService.findMine().subscribe({
      next: (notifications) => {
        this.notifications = notifications;
        this.isLoadingNotifications = false;
        this.hasLoadedNotifications = true;
      },
      error: (error: HttpErrorResponse) => {
        this.isLoadingNotifications = false;
        this.hasLoadedNotifications = true;
        this.notificationLoadError = this.getErrorMessage(error);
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
