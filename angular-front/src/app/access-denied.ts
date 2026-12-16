import { Component } from '@angular/core';

@Component({
  selector: 'app-access-denied',
  template: '<main class="container py-4"><h1>Accès refusé</h1><p>Votre compte ne possède pas le rôle requis.</p></main>',
})
export class AccessDenied {}
