import { TestBed } from '@angular/core/testing';
import { OAuthService } from 'angular-oauth2-oidc';
import { AuthService } from './auth.service';

/** JWT sin firma con el payload indicado (el frontend solo lo decodifica, no lo valida). */
function jwt(payload: object): string {
  const b64 = (o: object) => btoa(JSON.stringify(o)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  return `${b64({ alg: 'none' })}.${b64(payload)}.firma`;
}

describe('AuthService', () => {
  let oauth: jasmine.SpyObj<OAuthService>;
  let service: AuthService;

  beforeEach(() => {
    oauth = jasmine.createSpyObj<OAuthService>('OAuthService', [
      'getAccessToken', 'getIdentityClaims', 'hasValidAccessToken', 'initCodeFlow', 'logOut',
    ]);
    oauth.getIdentityClaims.and.returnValue({});
    TestBed.configureTestingModule({ providers: [AuthService, { provide: OAuthService, useValue: oauth }] });
    service = TestBed.inject(AuthService);
  });

  it('lee los roles de Amazon Cognito (cognito:groups)', () => {
    oauth.getAccessToken.and.returnValue(jwt({ 'cognito:groups': ['ADMIN'] }));
    expect(service.userRoles).toEqual(['ADMIN']);
  });

  it('lee los roles de Keycloak (realm_access.roles) sin duplicados', () => {
    oauth.getAccessToken.and.returnValue(jwt({ realm_access: { roles: ['OPERADOR', 'OPERADOR'] } }));
    expect(service.userRoles).toEqual(['OPERADOR']);
  });

  it('sin token no tiene roles', () => {
    oauth.getAccessToken.and.returnValue('');
    expect(service.userRoles).toEqual([]);
  });

  it('expone el access token y el estado de sesión del IDaaS', () => {
    oauth.getAccessToken.and.returnValue('abc');
    oauth.hasValidAccessToken.and.returnValue(true);
    expect(service.accessToken).toBe('abc');
    expect(service.isAuthenticated()).toBeTrue();
  });

  it('login inicia el flujo Authorization Code (PKCE)', () => {
    service.login();
    expect(oauth.initCodeFlow).toHaveBeenCalled();
  });
});
