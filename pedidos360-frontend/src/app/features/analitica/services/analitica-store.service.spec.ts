import { TestBed } from '@angular/core/testing';
import { Observable, of, throwError } from 'rxjs';
import { ApiService } from '../../../core/services/api.service';
import { MetricaAnalitica } from '../models/metrica.model';
import { AnaliticaStoreService } from './analitica-store.service';

describe('AnaliticaStoreService', () => {
  let respuesta: () => Observable<unknown>;
  let store: AnaliticaStoreService;
  const metricas = [{ estado: 'PENDIENTE', totalPedidos: 2, totalVendido: 1000 }] as unknown as MetricaAnalitica[];

  beforeEach(() => {
    respuesta = () => of(metricas);
    TestBed.configureTestingModule({
      providers: [{ provide: ApiService, useValue: { get: () => respuesta() } }],
    });
    store = TestBed.inject(AnaliticaStoreService);
  });

  it('carga las métricas y registra la sincronización', () => {
    store.cargar();
    expect(store.metricas()).toEqual(metricas);
    expect(store.error()).toBeNull();
    expect(store.ultimaSincronizacion()).not.toBeNull();
    expect(store.isLoading()).toBeFalse();
  });

  it('si la primera carga falla, muestra el error', () => {
    respuesta = () => throwError(() => new Error('401'));
    store.cargar();
    expect(store.error()).toContain('No se pudieron cargar');
    expect(store.isLoading()).toBeFalse();
  });

  it('un refresco silencioso fallido conserva los datos y no muestra error', () => {
    store.cargar();
    respuesta = () => throwError(() => new Error('401'));
    store.cargar(true);
    expect(store.metricas()).toEqual(metricas);
    expect(store.error()).toBeNull();
  });

  it('una recarga explícita fallida sí informa el error', () => {
    store.cargar();
    respuesta = () => throwError(() => new Error('500'));
    store.cargar();
    expect(store.error()).toContain('No se pudieron cargar');
  });
});
