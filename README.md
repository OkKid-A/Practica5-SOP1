# Practica 5 - Aeropuerto - Java

Simulación concurrente de un aeropuerto con **2 pistas** y múltiples aviones, diseñada para mostrar:

- Un escenario **DEADLOCK** (interbloqueo) causado por un uso incorrecto de `synchronized`.
- Un escenario **CORREGIDO** donde se elimina el interbloqueo aplicando un **orden global** de adquisición de locks (monitores).

## Ejecutar

Desde la carpeta del proyecto:

```bash
mvn -q -DskipTests package
java -cp target/classes org.cunoc.Main
```

El programa pedirá:

- Número total de aviones
- Aviones en tierra
- Aviones en el aire
- Modo: `deadlock` o `corregido`

## Qué observar

- En modo **deadlock**: el monitor imprimirá un diagnóstico y un reporte de deadlock (si el JVM lo detecta).
- En modo **corregido**: la simulación debería terminar normalmente.

## ¿Cómo sucede el deadlock en este proyecto?

En el modo **DEADLOCK** el programa incluye **dos aviones forzados** (dos hilos) que intentan realizar
una operación de seguridad que necesita bloquear **las dos pistas** al mismo tiempo.

La idea es provocar una situación típica de interbloqueo por orden inconsistente de adquisición de locks:

1. **Hilo A** (Avión forzado 1) bloquea primero la **Pista 2**.
2. **Hilo B** (Avión forzado 2) bloquea primero la **Pista 1**.
3. Para que el deadlock sea reproducible, ambos hilos se sincronizan para intentar el segundo lock a la vez.
4. Luego:
   - Hilo A intenta bloquear la **Pista 1**, pero está ocupada por el Hilo B.
   - Hilo B intenta bloquear la **Pista 2**, pero está ocupada por el Hilo A.

Como ninguno puede avanzar y ninguno libera el lock que ya tiene, el sistema queda **congelado**.

Esto cumple las 4 condiciones de Coffman:

1. **Exclusión mutua**: las pistas se protegen con monitores y solo un hilo puede entrar a la vez.
2. **Retención y espera**: cada hilo retiene una pista mientras espera la otra.
3. **No expropiación**: un lock tomado con `synchronized` no se puede quitar a la fuerza.
4. **Espera circular**: A espera a B y B espera a A.

### ¿Qué cambia en CORREGIDO?

En el modo **CORREGIDO** se evita el interbloqueo aplicando un **orden global** de adquisición de locks.
Es decir, si un hilo necesita bloquear ambas pistas, siempre las toma en el mismo orden (por ejemplo, primero
Pista 1 y luego Pista 2). Al eliminar la posibilidad de tomar los locks en orden inverso, se rompe la condición
de **espera circular** (Coffman #4).
