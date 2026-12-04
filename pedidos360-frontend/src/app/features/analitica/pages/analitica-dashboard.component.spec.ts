import { signal } from '@angular/core';
import { TestBed, discardPeriodicTasks, fakeAsync, tick } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { AnaliticaStoreService } from '../services/analitica-store.service';
import { AnaliticaDashboardComponent } from './analitica-dashboard.component';

describe('AnaliticaDashboardComponent (refresco en vivo)', () => {
  let autenticado: boolean;
  let cargar: jasmine.Spy;

  beforeEach(() => {
    autenticado = true;
    cargar = jasmine.createSpy('cargar');
    const store = {
      metricas: signal([]), isLoading: signal(false), error: signal(null), ultimaSincronizacion: signal(null), cargar,
    };
    TestBed.configureTestingModule({
      imports: [AnaliticaDashboardComponent],
      providers: [
        provideRouter([]),
        { provide: AnaliticaStoreService, useValue: store },
        {
          provide: AuthService,
          useValue: { isAuthenticated: () => autenticado, userRoles: ['ADMIN'], userName: 'Admin', logout: () => {} },
        },
      ],
    });
  });

  it('refresca cada 3 s mientras hay sesión', fakeAsync(() => {
    const fixture = TestBed.createComponent(AnaliticaDashboardComponent);
    fixture.detectChanges();
    expect(cargar).toHaveBeenCalledTimes(1);
    tick(6000);
    expect(cargar).toHaveBeenCalledTimes(3);
    fixture.destroy();
  }));

  it('no consulta sin sesión (cierre de sesión en curso)', fakeAsync(() => {
    const fixture = TestBed.createComponent(AnaliticaDashboardComponent);
    fixture.detectChanges();
    autenticado = false;
    tick(9000);
    expect(cargar).toHaveBeenCalledTimes(1);
    discardPeriodicTasks();
  }));

  it('deja de refrescar al salir de la vista', fakeAsync(() => {
    const fixture = TestBed.createComponent(AnaliticaDashboardComponent);
    fixture.detectChanges();
    fixture.destroy();
    tick(9000);
    expect(cargar).toHaveBeenCalledTimes(1);
  }));
});
