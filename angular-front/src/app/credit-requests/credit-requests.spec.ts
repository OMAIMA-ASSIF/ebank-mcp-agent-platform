import { ComponentFixture, TestBed } from '@angular/core/testing';
import { delay, of, throwError } from 'rxjs';
import { CreditRequests } from './credit-requests';
import { CreditRequest } from './credit-request.model';
import { CreditRequestsService } from './credit-requests.service';

describe('CreditRequests', () => {
  let fixture: ComponentFixture<CreditRequests>;
  let component: CreditRequests;
  let service: {
    create: ReturnType<typeof vi.fn>;
    createTelegramLinkCode: ReturnType<typeof vi.fn>;
    findMine: ReturnType<typeof vi.fn>;
  };

  const request: CreditRequest = {
    reference: 'CR-test-reference',
    amount: 12500,
    duration: 24,
    status: 'PENDING',
    statusLabel: 'En attente',
    channel: 'TELEGRAM',
    submittedAt: '2026-12-09T12:00:00Z',
  };

  beforeEach(async () => {
    service = {
      create: vi.fn(),
      createTelegramLinkCode: vi.fn(),
      findMine: vi.fn().mockReturnValue(of([request])),
    };

    await TestBed.configureTestingModule({
      imports: [CreditRequests],
      providers: [{ provide: CreditRequestsService, useValue: service }],
    }).compileComponents();

    fixture = TestBed.createComponent(CreditRequests);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('loads the client requests and shows their channel', () => {
    expect(component.requests).toEqual([request]);
    expect(fixture.nativeElement.textContent).toContain('CR-test-reference');
    expect(fixture.nativeElement.textContent).toContain('Telegram');
  });

  it('does not submit a request with an invalid amount or duration', () => {
    component.form.setValue({ amount: 0, duration: 0 });

    component.submit();

    expect(service.create).not.toHaveBeenCalled();
  });

  it('rejects a fractional duration', () => {
    component.form.setValue({ amount: 12500, duration: 1.5 });

    component.submit();

    expect(service.create).not.toHaveBeenCalled();
  });

  it('shows the reference returned after a successful submission', async () => {
    service.create.mockReturnValue(of(request).pipe(delay(0)));
    component.form.setValue({ amount: 12500, duration: 24 });

    component.submit();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(service.create).toHaveBeenCalledWith({ amount: 12500, duration: 24 });
    expect(fixture.nativeElement.textContent).toContain('CR-test-reference');
  });

  it('shows an explicit message when the server rejects the request', () => {
    service.create.mockReturnValue(throwError(() => ({ status: 401 })));
    component.form.setValue({ amount: 12500, duration: 24 });

    component.submit();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Connectez-vous avec un compte client');
  });

  it('displays the one-time Telegram link code returned by the API', () => {
    service.createTelegramLinkCode.mockReturnValue(of({
      code: 'one-time-code',
      expiresAt: '2026-12-09T12:10:00Z',
    }));

    fixture.nativeElement.querySelector('button[type="button"]').click();
    fixture.detectChanges();

    expect(service.createTelegramLinkCode).toHaveBeenCalledOnce();
    expect(fixture.nativeElement.textContent).toContain('/link one-time-code');
  });
});
