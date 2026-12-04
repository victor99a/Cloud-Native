import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../environments/environment';
import { AuthService } from '../auth/auth.service';
import { authInterceptor } from './auth.interceptor';

describe('authInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let token: string;
  const api = `${environment.apiGatewayUrl}/api`;

  beforeEach(() => {
    token = 'jwt-de-prueba';
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { get accessToken() { return token; } } },
      ],
    });
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('adjunta el JWT como Bearer en las llamadas a la API', () => {
    http.get(`${api}/pedidos`).subscribe();

    const req = httpMock.expectOne(`${api}/pedidos`);
    expect(req.request.headers.get('Authorization')).toBe('Bearer jwt-de-prueba');
    req.flush([]);
  });

  it('no envía el token a terceros (p. ej. el IDaaS)', () => {
    const idaas = `${environment.auth.issuer}/.well-known/openid-configuration`;
    http.get(idaas).subscribe();

    const req = httpMock.expectOne(idaas);
    expect(req.request.headers.has('Authorization')).toBeFalse();
    req.flush({});
  });

  it('no agrega encabezado si el usuario no tiene token', () => {
    token = '';
    http.get(`${api}/productos`).subscribe();

    const req = httpMock.expectOne(`${api}/productos`);
    expect(req.request.headers.has('Authorization')).toBeFalse();
    req.flush([]);
  });
});
