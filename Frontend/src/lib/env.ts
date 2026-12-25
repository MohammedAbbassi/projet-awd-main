export const APP_ENV = {
  apiBaseUrl: process.env.NEXT_PUBLIC_API_BASE_URL || 'http://localhost:8080/api/v1',
  marketingPrefixUrl: process.env.NEXT_PUBLIC_MARKETING_PREFIX_URL || 'http://localhost:8080/MARKETING',
  gatewayActuatorUrl: process.env.NEXT_PUBLIC_GATEWAY_ACTUATOR_URL || '/gateway-actuator',
  marketingActuatorUrl: process.env.NEXT_PUBLIC_MARKETING_ACTUATOR_URL || '/marketing-actuator',
  swaggerGatewayUrl: process.env.NEXT_PUBLIC_SWAGGER_GATEWAY_URL || 'http://localhost:8080/swagger-ui.html',
  eurekaDashboardUrl: process.env.NEXT_PUBLIC_EUREKA_DASHBOARD_URL || 'http://localhost:8761',
  keycloak: {
    url: process.env.NEXT_PUBLIC_KEYCLOAK_URL || 'http://localhost:8180',
    realm: process.env.NEXT_PUBLIC_KEYCLOAK_REALM || 'tijara360',
    clientId: process.env.NEXT_PUBLIC_KEYCLOAK_CLIENT_ID || 'tijara-frontend',
  },
} as const;
