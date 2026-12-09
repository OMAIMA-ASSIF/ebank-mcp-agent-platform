import { Routes } from '@angular/router';
import {Accounts} from './accounts/accounts';
import {BotUi} from './bot-ui/bot-ui';
import { CreditRequests } from './credit-requests/credit-requests';

export const routes: Routes = [
  {path : "accounts", component: Accounts},
  {path : "credit-requests", component: CreditRequests},
  {path : "bot", component: BotUi}
];
