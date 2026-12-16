import { Injectable, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { runtimeConfig } from '../config/runtime-config';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak = new Keycloak(runtimeConfig.keycloak);

  readonly isAuthenticated = signal(false);
  readonly roles = signal<string[]>([]);
  readonly initializationError = signal<string | null>(null);

  async initialize(): Promise<void> {
    try {
      const authenticated = await this.keycloak.init({
        onLoad: 'check-sso',
        pkceMethod: 'S256',
        checkLoginIframe: false,
      });
      this.updateAuthenticationState(authenticated);
    } catch (error) {
      this.initializationError.set(
        error instanceof Error ? error.message : 'Impossible de joindre le serveur Keycloak.',
      );
    }
  }

  async login(redirectUri = window.location.origin): Promise<void> {
    await this.keycloak.login({ redirectUri });
  }

  async logout(): Promise<void> {
    await this.keycloak.logout({ redirectUri: window.location.origin });
    this.updateAuthenticationState(false);
  }

  hasRole(role: string): boolean {
    return this.roles().includes(role);
  }

  async getAccessToken(): Promise<string | null> {
    if (!this.isAuthenticated()) {
      return null;
    }

    await this.keycloak.updateToken(30);
    this.updateAuthenticationState(this.keycloak.authenticated ?? false);
    return this.keycloak.token ?? null;
  }

  private updateAuthenticationState(authenticated: boolean): void {
    const roles = this.keycloak.tokenParsed?.realm_access?.roles ?? [];
    this.isAuthenticated.set(authenticated);
    this.roles.set(authenticated ? roles : []);
    this.initializationError.set(null);
  }
}
