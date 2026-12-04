import { Injectable, inject, signal } from '@angular/core';
import { ApiService } from '../../../core/services/api.service';
import { MetricaAnalitica } from '../models/metrica.model';

@Injectable({ providedIn: 'root' })
export class AnaliticaStoreService {
  private readonly api = inject(ApiService);

  private readonly _metricas = signal<MetricaAnalitica[]>([]);
  private readonly _isLoading = signal(false);
  private readonly _error = signal<string | null>(null);
  private readonly _ultimaSincronizacion = signal<Date | null>(null);

  readonly metricas = this._metricas.asReadonly();
  readonly isLoading = this._isLoading.asReadonly();
  readonly error = this._error.asReadonly();
  readonly ultimaSincronizacion = this._ultimaSincronizacion.asReadonly();

  /**
   * Carga el resumen de métricas.
   * @param silencioso si es true (refresco automático) no muestra el loader,
   *                   para que la vista se actualice sin parpadeos. Si un refresco
   *                   silencioso falla y ya hay métricas en pantalla, se conservan
   *                   (un corte puntual no reemplaza los datos por un error); el
   *                   próximo refresco exitoso actualiza la hora de sincronización.
   */
  cargar(silencioso = false): void {
    if (!silencioso) {
      this._isLoading.set(true);
    }
    this.api.get<MetricaAnalitica[]>('/analitica/resumen').subscribe({
      next: (metricas) => {
        this._metricas.set(metricas);
        this._error.set(null);
        this._ultimaSincronizacion.set(new Date());
        this._isLoading.set(false);
      },
      error: () => {
        this._isLoading.set(false);
        if (silencioso && this._ultimaSincronizacion() !== null) {
          return;
        }
        this._error.set('No se pudieron cargar las métricas de analítica.');
      },
    });
  }
}
