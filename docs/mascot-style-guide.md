# Guía de estilo del personaje — El Sapo y la Llama de Memo

## 1. Identidad visual y paleta
- **Paleta estricta**:
  - Negro puro `#000000`: contornos exteriores (grosor ~5.5% del ancho del lienzo), pupilas y fondos.
  - Blanco puro `#FFFFFF`: cuerpo del sapo, esclerótica y núcleo de la llama encendida.
  - Rojo principal `#E11D2E`: mejillas del sapo, ojos en modo enojado/insistente y cuerpo exterior de la llama encendida.
  - Gris carbón `#1A1A1E` y `#2E2E35`: llama apagada y mejillas en modo dormido.
- **Proporciones**:
  - Cuerpo/cabeza ancha ovalada (80% ancho x 58% alto, esquinas redondeadas).
  - Dos ojos circulares sobresalientes en la parte superior (radio ~14.5% del ancho).
  - Legible a 24 dp (barra de estado), 48 dp (widget) y 76 dp (pantalla Hoy).

## 2. Hoja de expresiones (6 estados mínimos)
1. **Contento (`HAPPY`)**: pupilas negras centradas, sonrisa curva amplia, mejillas rojas. Se usa cuando todas las tareas de hoy están hechas.
2. **Neutro (`NEUTRAL`)**: pupilas centradas, boca recta, mejillas rojas. Día en curso sin pendientes urgentes.
3. **Preocupado / Insistente (`WORRIED`)**: pupilas levemente hacia arriba, boca ondulada. Hay pendientes hoy.
4. **Enojado / Decepcionado (`ANGRY`)**: pupilas rojas, cejas en V hacia el centro, boca invertida. Día cerrado con faltas o racha cortada.
5. **Dormido (`SLEEPING`)**: ojos cerrados en línea horizontal, boca en círculo pequeño, mejillas en gris carbón. Notificaciones desactivadas o fuera de franja horaria.
6. **Celebración (`CELEBRATING`)**: ojos en arco alegre, sonrisa amplia, rebote suave *squash & stretch* en hitos de 3, 7, 30 y 100 días.

## 3. La Llama
- **Apagada**: silueta en `#1A1A1E` con trazo `#2E2E35`. Indica que faltan tareas hoy (si hay racha previa viva, aparece junto al número en juego).
- **Encendida**: silueta en `#E11D2E` con trazo negro y núcleo interior en `#FFFFFF`. Animación de crecimiento y parpadeo suave continuo (respetando `ANIMATOR_DURATION_SCALE == 0`).

## 4. Registro y licencia
Todos los vectores fueron creados desde cero en código (`ToadView.kt`, `FlameView.kt` y `VectorDrawable` XML) bajo licencia **MIT** del proyecto. Ver [asset-manifest.json](asset-manifest.json).
