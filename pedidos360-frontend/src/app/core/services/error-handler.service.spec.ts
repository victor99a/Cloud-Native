import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { ErrorHandlerService } from './error-handler.service';
import { LoggerService } from './logger.service';

describe('ErrorHandlerService', () => {
  let service: ErrorHandlerService;
  let router: jasmine.SpyObj<Router>;

  beforeEach(() => {
    router = jasmine.createSpyObj<Router>('Router', ['navigate']);
    TestBed.configureTestingModule({
      providers: [
        { provide: Router, useValue: router },
        { provide: LoggerService, useValue: jasmine.createSpyObj('LoggerService', ['error', 'info', 'warn', 'debug']) },
      ],
    });
    service = TestBed.inject(ErrorHandlerService);
  });

  const http = (status: number, error: unknown = null) => new HttpErrorResponse({ status, error });

  it('401: pide iniciar sesión de nuevo y redirige a /login', () => {
    expect(service.handle(http(401))).toContain('sesión expiró');
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
  });

  it('403: informa falta de permisos sin redirigir', () => {
    expect(service.handle(http(403))).toContain('No tienes permisos');
    expect(router.navigate).not.toHaveBeenCalled();
  });

  it('400: muestra el mensaje de validación del backend', () => {
    expect(service.handle(http(400, { message: 'El stock no puede ser negativo' }))).toBe('El stock no puede ser negativo');
  });

  it('0: informa que no hay conexión con el servidor', () => {
    expect(service.handle(http(0))).toContain('No se pudo conectar');
  });

  it('errores que no son HTTP devuelven un mensaje genérico', () => {
    expect(service.handle(new Error('boom'))).toBe('Ocurrió un error inesperado');
  });
});
