import { ComponentFixture, TestBed } from '@angular/core/testing';
import { delay, of, throwError } from 'rxjs';
import {
  AdvisorCreditRequest,
  CreditRequestStatistics,
} from './advisor-credit-request.model';
import { AdvisorCreditRequests } from './advisor-credit-requests';
import { AdvisorCreditRequestsService } from './advisor-credit-requests.service';

describe('AdvisorCreditRequests', () => {
  let fixture: ComponentFixture<AdvisorCreditRequests>;
  let component: AdvisorCreditRequests;
  let service: {
    findAll: ReturnType<typeof vi.fn>;
    getStatistics: ReturnType<typeof vi.fn>;
    decide: ReturnType<typeof vi.fn>;
  };

  const now = new Date();
  const today = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
  const pendingRequest: AdvisorCreditRequest = {
    reference: 'CR-advisor-pending',
    amount: 12500,
    duration: 24,
    status: 'PENDING',
    statusLabel: 'En attente',
    channel: 'TELEGRAM',
    submittedAt: `${today}T10:00:00Z`,
  };
  const statistics: CreditRequestStatistics = {
    from: today.slice(0, 8) + '01',
    to: today,
    pendingCount: 1,
    acceptedCount: 2,
    refusedCount: 3,
    averageDecisionTimeSeconds: 5400,
  };

  beforeEach(async () => {
    service = {
      findAll: vi.fn().mockReturnValue(of([pendingRequest])),
      getStatistics: vi.fn().mockReturnValue(of(statistics)),
      decide: vi.fn().mockReturnValue(of({ ...pendingRequest, status: 'ACCEPTED' })),
    };

    await TestBed.configureTestingModule({
      imports: [AdvisorCreditRequests],
      providers: [{ provide: AdvisorCreditRequestsService, useValue: service }],
    }).compileComponents();

    fixture = TestBed.createComponent(AdvisorCreditRequests);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('loads adviser statistics and requests from the API', () => {
    expect(service.findAll).toHaveBeenCalledOnce();
    expect(service.getStatistics).toHaveBeenCalledWith(component.firstDayOfMonth, component.today);
    expect(fixture.nativeElement.textContent).toContain('CR-advisor-pending');
    expect(fixture.nativeElement.textContent).toContain('Telegram');
    expect(fixture.nativeElement.querySelector('[data-testid="pending-count"]').textContent).toContain('1');
    expect(fixture.nativeElement.querySelector('[data-testid="accepted-count"]').textContent).toContain('2');
    expect(fixture.nativeElement.querySelector('[data-testid="refused-count"]').textContent).toContain('3');
    expect(fixture.nativeElement.querySelector('[data-testid="average-decision-time"]').textContent).toContain('5,400');
  });

  it('updates the dashboard when the API responds asynchronously', async () => {
    service.findAll.mockReturnValue(of([pendingRequest]).pipe(delay(0)));
    service.getStatistics.mockReturnValue(of(statistics).pipe(delay(0)));

    fixture = TestBed.createComponent(AdvisorCreditRequests);
    component = fixture.componentInstance;
    fixture.autoDetectChanges();

    expect(fixture.nativeElement.textContent).toContain('Chargement du tableau de bord…');
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('CR-advisor-pending');
    expect(fixture.nativeElement.textContent).not.toContain('Chargement du tableau de bord…');
  });

  it('requests statistics for the chosen period and filters listed requests by deposit date', () => {
    const outsidePeriod: AdvisorCreditRequest = {
      ...pendingRequest,
      reference: 'CR-outside-period',
      submittedAt: '2026-01-31T23:59:59Z',
    };
    service.findAll.mockReturnValue(of([pendingRequest, outsidePeriod]));
    component.fromDate = today;
    component.toDate = today;

    component.applyDateFilter();
    fixture.detectChanges();

    expect(service.getStatistics).toHaveBeenLastCalledWith(today, today);
    expect(component.requestsInPeriod.map((request) => request.reference))
      .toEqual(['CR-advisor-pending']);
  });

  it('does not call the API with a reversed date range', () => {
    component.fromDate = '2026-03-02';
    component.toDate = '2026-03-01';

    component.applyDateFilter();

    expect(service.getStatistics).toHaveBeenCalledOnce();
    expect(component.rangeError()).toContain('période valide');
  });

  it('requires a refusal reason and sends the trimmed reason to the API', () => {
    component.decide(pendingRequest, 'REFUSED');
    expect(service.decide).not.toHaveBeenCalled();

    component.setRefusalReason(pendingRequest.reference, '  Motif requis  ');
    component.decide(pendingRequest, 'REFUSED');

    expect(service.decide).toHaveBeenCalledWith(pendingRequest.reference, {
      decision: 'REFUSED',
      reason: 'Motif requis',
    });
  });

  it('sends an acceptance decision without a refusal reason', () => {
    component.decide(pendingRequest, 'ACCEPTED');

    expect(service.decide).toHaveBeenCalledWith(pendingRequest.reference, {
      decision: 'ACCEPTED',
    });
  });

  it('shows an explicit message when the secured API denies access', () => {
    service.findAll.mockReturnValue(throwError(() => ({ status: 403 })));

    component.applyDateFilter();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('compte Conseiller');
  });
});
