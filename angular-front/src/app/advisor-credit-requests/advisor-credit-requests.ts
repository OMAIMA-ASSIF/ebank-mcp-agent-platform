import { HttpErrorResponse } from '@angular/common/http';
import { CommonModule } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import {
  AdvisorCreditRequest,
  CreditRequestDecision,
  CreditRequestStatistics,
  DecideCreditRequest,
} from './advisor-credit-request.model';
import { AdvisorCreditRequestsService } from './advisor-credit-requests.service';

@Component({
  imports: [CommonModule, FormsModule],
  selector: 'app-advisor-credit-requests',
  templateUrl: './advisor-credit-requests.html',
})
export class AdvisorCreditRequests implements OnInit {
  private readonly service = inject(AdvisorCreditRequestsService);

  readonly today = this.toDateInputValue(new Date());
  readonly firstDayOfMonth = `${this.today.slice(0, 8)}01`;

  fromDate = this.firstDayOfMonth;
  toDate = this.today;
  appliedFromDate = this.firstDayOfMonth;
  appliedToDate = this.today;
  requests: AdvisorCreditRequest[] = [];
  statistics: CreditRequestStatistics | null = null;
  refusalReasons: Record<string, string> = {};
  isLoading = false;
  decidingReference: string | null = null;
  rangeError: string | null = null;
  loadError: string | null = null;
  decisionError: string | null = null;
  decisionSuccess: string | null = null;

  ngOnInit(): void {
    this.loadDashboard();
  }

  get requestsInPeriod(): AdvisorCreditRequest[] {
    return this.requests.filter((request) => {
      const submittedDate = request.submittedAt.slice(0, 10);
      return submittedDate >= this.appliedFromDate && submittedDate <= this.appliedToDate;
    });
  }

  applyDateFilter(): void {
    this.rangeError = null;
    if (!this.fromDate || !this.toDate || this.fromDate > this.toDate) {
      this.rangeError = 'Choisissez une période valide : la date de début doit précéder la date de fin.';
      return;
    }

    this.loadDashboard();
  }

  setRefusalReason(reference: string, reason: string): void {
    this.refusalReasons[reference] = reason;
  }

  decide(request: AdvisorCreditRequest, decision: CreditRequestDecision): void {
    this.decisionError = null;
    this.decisionSuccess = null;

    const body: DecideCreditRequest = { decision };
    if (decision === 'REFUSED') {
      const reason = this.refusalReasons[request.reference]?.trim();
      if (!reason) {
        this.decisionError = `Saisissez un motif pour refuser la demande ${request.reference}.`;
        return;
      }
      body.reason = reason;
    }

    this.decidingReference = request.reference;
    this.service.decide(request.reference, body).subscribe({
      next: () => {
        this.decidingReference = null;
        this.decisionSuccess = `La demande ${request.reference} a été traitée.`;
        this.loadDashboard();
      },
      error: (error: HttpErrorResponse) => {
        this.decidingReference = null;
        this.decisionError = this.getErrorMessage(error);
      },
    });
  }

  private loadDashboard(): void {
    this.isLoading = true;
    this.loadError = null;
    const from = this.fromDate;
    const to = this.toDate;

    forkJoin({
      requests: this.service.findAll(),
      statistics: this.service.getStatistics(from, to),
    }).subscribe({
      next: ({ requests, statistics }) => {
        this.requests = requests;
        this.statistics = statistics;
        this.appliedFromDate = from;
        this.appliedToDate = to;
        this.isLoading = false;
      },
      error: (error: HttpErrorResponse) => {
        this.isLoading = false;
        this.loadError = this.getErrorMessage(error);
      },
    });
  }

  private getErrorMessage(error: HttpErrorResponse): string {
    if (error.status === 401 || error.status === 403) {
      return 'Accès refusé. Connectez-vous avec un compte Conseiller.';
    }
    if (error.status === 409) {
      return 'Cette demande a déjà été traitée. Actualisez le tableau de bord.';
    }
    return 'Impossible de charger ou de mettre à jour les demandes. Vérifiez le service et réessayez.';
  }

  private toDateInputValue(date: Date): string {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }
}
