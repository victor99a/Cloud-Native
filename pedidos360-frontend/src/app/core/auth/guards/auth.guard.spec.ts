import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { AuthService } from '../auth.service';
import { authGuard, rolesGuard } from './auth.guard';

describe('guards de autenticación', () => {
  let auth: { isAuthenticated: jasmine.Spy; userRoles: string[] };
  const route = {} as ActivatedRouteSnapshot;
  const state = {} as RouterStateSnapshot;

  beforeEach(() => {
    auth = { isAuthenticated: jasmine.createSpy('isAuthenticated'), userRoles: [] };
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: AuthService, useValue: auth }],
    });
  });

  const run = (guard: typeof authGuard) => TestBed.runInInjectionContext(() => guard(route, state));
  const url = (result: unknown) => TestBed.inject(Router).serializeUrl(result as UrlTree);

  it('authGuard deja pasar a un usuario autenticado', () => {
    auth.isAuthenticated.and.returnValue(true);
    expect(run(authGuard)).toBeTrue();
  });

  it('authGuard redirige a /login si no hay sesión', () => {
    auth.isAuthenticated.and.returnValue(false);
    expect(url(run(authGuard))).toBe('/login');
  });

  it('rolesGuard permite el acceso con un rol autorizado (sin importar mayúsculas)', () => {
    auth.userRoles = ['operador'];
    expect(run(rolesGuard(['ADMIN', 'OPERADOR']))).toBeTrue();
  });

  it('rolesGuard redirige al dashboard con un rol no autorizado', () => {
    auth.userRoles = ['CLIENTE'];
    expect(url(run(rolesGuard(['ADMIN', 'OPERADOR'])))).toBe('/dashboard');
  });
});
