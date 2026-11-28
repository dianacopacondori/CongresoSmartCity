# Cobertura de pruebas M13

**Proyecto:** CongresoSmartCity  
**Estado:** M13 implementado; se añadieron pruebas de integración y seguridad del negocio.

## Recorridos cubiertos

| Requisito | Prueba |
|---|---|
| Registro, login, inscripción, pago completo, ponencia y taller, agenda, fotocheck PDF, asistencia y reporte Excel | `FlujoIntegralCongresoPostgresIT` |
| Aislamiento de agenda y asistencias entre asistentes A/B, y rechazo de mutaciones sobre inscripción y pago ajenos | `AccesoCruzadoPostgresIT` |
| Doble check-in simultáneo con una sola asistencia persistida | `ConcurrenciaNegocioPostgresIT` |
| Competencia por último cupo y doble envío de la misma selección de actividad | `UltimoCupoPostgresIT` |
| Titularidad de perfil, pagos e inscripción | `AsistentePerfilPostgresIT`, `PagoSimuladoPostgresIT`, `InscripcionTitularidadPostgresIT` |
| CSRF y roles para recuperación, recursos admin, actividades, pagos, asistencia, fotocheck y bajas | Pruebas MockMvc existentes de recuperación, recursos, actividad, pagos, asistencia, fotocheck y bajas administrativas |

Las pruebas de flujo usan `@Transactional` para revertir sus datos. La prueba concurrente confirma una fixture compartida por transacciones independientes y la elimina explícitamente al finalizar. Los POST ejercitados incluyen CSRF; las pruebas de vistas existentes verifican además roles autorizados y rechazados.

La suite comprueba controladores, seguridad, respuestas y vistas mediante MockMvc. La interacción visual real en un navegador no está incluida en estos recorridos automatizados.

## Comandos Maven

Desde la raíz `CongresoSmartCity-main`:

```powershell
mvn "-Dtest=FlujoIntegralCongresoPostgresIT,AccesoCruzadoPostgresIT,ConcurrenciaNegocioPostgresIT,UltimoCupoPostgresIT,InscripcionTitularidadPostgresIT,PagoSimuladoPostgresIT,AsistentePerfilPostgresIT,AsistenciaRegistroPostgresIT" test
mvn test
```
