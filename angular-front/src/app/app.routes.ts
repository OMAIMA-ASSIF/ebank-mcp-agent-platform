import { Routes } from '@angular/router';
import {Accounts} from './accounts/accounts';
import {BotUi} from './bot-ui/bot-ui';
import { CreditRequests } from './credit-requests/credit-requests';
import { AccessDenied } from './access-denied';
import { clientRoleGuard } from './guards/client-role.guard';
import { AdvisorCreditRequests } from './advisor-credit-requests/advisor-credit-requests';
import { advisorRoleGuard } from './guards/advisor-role.guard';

export const routes: Routes = [
  {path : "accounts", component: Accounts},
  {path : "credit-requests", component: CreditRequests, canActivate: [clientRoleGuard]},
  {
    path: 'advisor/credit-requests',
    component: AdvisorCreditRequests,
    canActivate: [advisorRoleGuard],
  },
  {path : "access-denied", component: AccessDenied},
  {path : "bot", component: BotUi}
];
