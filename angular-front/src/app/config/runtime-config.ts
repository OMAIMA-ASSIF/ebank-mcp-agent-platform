export const runtimeConfig = {
  apiBaseUrl: 'http://localhost:9999',
  keycloak: {
    url: 'http://localhost:8080',
    realm: 'ebank',
    clientId: 'ebank-angular',
  },
} as const;
