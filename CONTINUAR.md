# CONTINUAR EL PROYECTO — Zombie Gallery

Este archivo es para otra sesión de otra IA (o de Claude). Con este zip alcanza: no hace falta nada más.

## Mensaje para pegar al empezar la otra sesión

> Adjunto el proyecto "Zombie Gallery" (app de galería para Android, en Kotlin, que se compila con GitHub Actions). Leé primero `CONTINUAR.md` y `README.md` del zip. Respondeme en español argentino. No cambies ni compiles nada hasta que yo te diga explícitamente que empiece. Antes de empezar cualquier cambio, hacé todas las preguntas que necesites.

## Quién es el usuario y cómo trabaja

- Usa el crédito **"By P.V.M."** en sus programas. Habla español rioplatense (voseo): la interfaz de las apps y las respuestas van en español argentino.
- **No empezar a construir ni compilar nada hasta que diga explícitamente que empiece.**
- **Antes de empezar un proyecto, hacer todas las preguntas necesarias.**
- La app es solo para uso personal.
- Quiere que se le entregue lo compilado/armado (no solo el código). Esta app se compila en GitHub Actions.
- **Siempre se le entregan dos zips:** el de la app (el proyecto, para subir a GitHub y compilar) y el de continuar (este, con `CONTINUAR.md` y `tools/`, para seguirlo en otra sesión sin hacer nada más). Entregar los dos cada vez que cambie la app.

## Estilo gráfico (de sus otros programas, como "Zombie Monitor")

- Tema oscuro con verde zombie, fuentes zombie (`Dark_Zombie.ttf` para nombres de programas, `Scary_Zombie.ttf` para botones).
- Esta app **no tiene splash, ni sonidos de inicio o cierre, ni cartel de título**: solo el icono.
- La imagen "Zombie Button" se crea pero **no se usa hasta que él lo pida**.

## Qué tiene que hacer la app (pedido del usuario)

- Nombre: **Zombie Gallery**. App de galería para Android, compilada en GitHub.
- Ver fotos por **carpeta**, por **fecha** y por **nombre** (la vista "todo junto" / pestaña "Todo" **se eliminó** a pedido del usuario). Todas con **botón de invertir** el orden, representado por dos **flechas** (una arriba más clara y otra abajo más oscura, que se cambian los colores al invertir); la fecha es la **del archivo**.
- Una sola línea arriba: pestañas, flechas, **Duplicados** (mismo tamaño que las pestañas) y **engranaje** de opciones (protección, carpetas por fila, espacio entre portadas).
- Barra de selección **solo con iconos** (X roja, "Todo", compartir, mover, copiar, escudo, lápiz, hoja escrita con la información, papelera roja).
- **Borrar** (sin papelera), **renombrar**, **compartir**, **mover y copiar** entre carpetas, **selección múltiple**.
- **Buscar duplicados y parecidos**, con opción de seleccionar para borrar.
- **Editar:** recortar, rotar, invertir vertical y horizontal.
- **Ver datos/info** de la imagen.
- **Zoom y deslizar**; con **doble toque vuelve al tamaño original**.
- **Ocultar carpetas con contraseña** (escudo al elegir una carpeta dejándola apretada, o engranaje → Configurar protección, donde también se cambia la contraseña pidiendo la anterior); para verlas se activa el pedido de contraseña con **10 toques/clics en cualquier parte de la pantalla**.
- **Carpetas enteras:** al dejar apretada una carpeta se puede borrar, mover, copiar o proteger la carpeta entera.
- **Sin soporte de audio** (wav, mp3, etc.), pero **sí imágenes animadas de todo tipo y videos**. Video con control básico (play, pausa, barra), compartir y borrar; el volumen lo maneja el teléfono.
- **No** lleva: papelera, favoritos, diapositivas.
- Icono: inventado, acorde (hecho: lente de cámara con ojo zombie).

## Estado actual

- Código escrito completo (Kotlin + vistas XML, minSdk 28, targetSdk 34, AGP 8.5.2, Kotlin 1.9.24, Gradle 8.7 con wrapper).
- **La primera versión el usuario la compiló en GitHub y la probó: dice que "está muy buena".** La sesión donde se escribió no tenía Android SDK, así que el código nunca se compiló localmente; lo único que se revisa ahí es que los XML estén bien formados y que existan todas las referencias `R.id`/`R.layout`/`R.color`.
- **Segunda ronda de cambios (pedida el 2026-12-08), hecha pero todavía sin compilar ni probar:**
  1. En la pestaña Carpetas, cada portada muestra el nombre **arriba** y la cantidad de archivos **abajo**, ambos sobre la imagen (`item_folder.xml`, `GridAdapter.kt`).
  2. Las pestañas al **80%** del tamaño de los botones comunes: alto 32dp (antes 40dp), texto 11,2sp (antes 14sp) (`themes.xml` estilo `ZTab`).
  3. **Dejando apretada una carpeta se elige** (varias a la vez) y la barra de selección permite Mover, Copiar, Proteger/Desproteger, Borrar e información. Se interpretó así (confirmar con el usuario si no era lo que quería):
     - **Borrar:** borra las fotos y videos que la galería lista en esa carpeta; si la carpeta queda vacía, la borra. No toca archivos que no sean fotos/videos ni subcarpetas.
     - **Mover/Copiar:** mueve o copia la carpeta **entera, con todo su contenido**, adentro de la carpeta destino que se elige (queda como subcarpeta; si ya existe ese nombre, agrega " (1)"). No se puede meter una carpeta dentro de sí misma. Mantiene la fecha de los archivos al copiar. Si la carpeta estaba protegida, la protección la sigue al moverla y la copia también queda protegida.
     - **Proteger:** la oculta con contraseña (pide crear la contraseña la primera vez).
     (`MainActivity.kt`, `FileOps.kt` `deleteFolder`/`transferFolder`, `App.kt` `renameHidden`.)
- **Tercera ronda de cambios (pedida el 2026-12-08), hecha pero todavía sin compilar ni probar** (el usuario no informó si compiló la segunda ronda ni si hubo errores; si trae un log de errores, corregir primero eso):
  1. **Barra de arriba en una sola línea** (`activity_main.xml`, `barTop`, `weightSum 5`): pestañas Carpetas | Fecha | Nombre (peso 1 cada una), **flechas de orden** (`btnOrder`, ImageButton, peso 0,5), **Duplicados** (`btnDup`, estilo `ZTabAction`, peso 1, mismo tamaño que las pestañas) y **engranaje** (`btnOptions`, peso 0,5). Cada botón de texto usa `autoSizeTextType` para que entre el texto.
  2. **Se eliminó la pestaña "Todo".** `tab` ahora vale 0 a 2; si en las preferencias quedó guardado un 3 (versión vieja), se vuelve a 0 (`MainActivity.onCreate`).
  3. **Flechas de orden** (`ic_order.xml`, colores `res/color/z_arrow_up.xml` y `z_arrow_down.xml`): una flecha hacia arriba y otra hacia abajo; con el orden normal la de arriba es clara (`z_green`) y la de abajo oscura (`z_arrow_dim`); con el orden invertido se cambian. Se logra con `btnOrder.isActivated = inv` en `render()` (estado `state_activated` en el selector). Decisión: "orden normal" = la preferencia `inverted` en falso (A→Z en Carpetas y Nombre; más nuevas primero en Fecha y dentro de una carpeta); no es semántico "arriba = ascendente".
  4. **Engranaje → Opciones** (`Settings.kt`): *Configurar protección* (Cambiar contraseña pidiendo la anterior; Proteger carpetas con lista de tildes, creando la contraseña si no existe; Desproteger carpetas, que pide la contraseña salvo que ya esté desbloqueado en la sesión, sin desbloquear la vista), *Carpetas por fila* (1 a 6, `App.folderCols()`, por defecto 3; solo afecta la vista de carpetas, no la grilla de fotos) y *Espacio entre portadas* (`App.folderGap()`, por defecto con espacio; es el `padding` de 2dp del ítem `item_folder.xml`, que `GridAdapter` pone en 0 si se desactiva; solo afecta las portadas de carpeta, no las miniaturas de fotos). El tamaño del texto de la portada se ajusta según las columnas.
  5. **Barra de selección solo con iconos** (`barSel`, ahora un `LinearLayout` con pesos iguales, sin scroll): X roja (cancelar), **"Todo"** (texto; antes "Todas"), compartir, mover (carpeta con flecha a otra), copiar (dos carpetas superpuestas), escudo (proteger; `ic_shield_off`, escudo tachado, cuando todo lo elegido ya está protegido), lápiz (renombrar, de a una), **hoja escrita** (información) y papelera roja (borrar). **"Ruta" y el viejo "Info" se unieron en la hoja**: con una carpeta o varias muestra ruta, cantidad de archivos (fotos/videos), tamaño, fechas más nueva/más vieja, subcarpetas y si está protegida (`Z.showFoldersInfo`); con una sola foto/video usa `Z.showInfo` (EXIF, etc.); con varias muestra el resumen y la lista (`Z.showFilesInfo`, hasta 60 ítems).
  6. (Resuelto en la cuarta ronda: el visor también quedó solo con iconos.) Las demás pantallas (Duplicados, Editar, controles de video Play/Pausa) siguen con texto.
  7. Iconos nuevos en `res/drawable/ic_*.xml` (vectores). El engranaje se generó con `tools/make_gear.py`. `tools/preview_icons.py` dibuja todos los iconos en un PNG (hace falta Playwright) y `tools/check_project.py` revisa XML y referencias a recursos y tipos de los botones (una alarma conocida y falsa: `btnDelete` existe en dos layouts con tipos distintos).
- **Cuarta ronda de cambios (pedida el 2026-12-19), hecha pero todavía sin compilar ni probar.** El usuario confirmó que las rondas 2 y 3 compilaron y funcionan. Lo nuevo (versión 1.1 con iconos y buscador chico; después versión 1.2 con el buscador grande):
  1. **Visor con solo iconos** (`activity_viewer.xml`, ahora `ImageButton`, sin scroll, ocho botones de igual ancho). Orden pedido: compartir, copiar, mover, editar, renombrar, info, buscar, borrar (rojo). Iconos nuevos: `ic_crop.xml` (editar la imagen: recortar/girar/voltear) e `ic_search.xml` (lupa); renombrar usa el lápiz `ic_edit`. El botón de editar se ve apagado (`alpha` 0,35) con videos, GIF e imágenes animadas.
  2. **Dejando apretado un botón de icono se ve su nombre** en fuente Scary_Zombie, 1,5 s (`Z.attachHint`, `PopupWindow`). Se aplica solo desde `Z.applyFont` a todo `ImageButton` con `contentDescription` (visor, barra de arriba y barra de selección).
  3. **`Scary_Zombie.ttf` ya está en `app/src/main/assets/fonts/`** (la pasó el usuario). Le falta el carácter "…", que Android reemplaza con la fuente del sistema.
  4. **Buscador por contenido con modelo grande** (versión 1.2, `versionCode` 3; reemplazó a un primer buscador con ML Kit de etiquetas, que ya no existe). Archivos: `Clip.kt` (motor, descarga, índice, tokenizador) y `Search.kt` (diálogos y flujo). Lupa en la barra de arriba de la principal (`btnSearch`, peso 0,5; `weightSum` 5,5) y en el visor (`vSearch`).
     - **Modelo:** CLIP ViT-B/32 de OpenAI, cuantizado, en ONNX, de `Xenova/clip-vit-base-patch32` (Hugging Face): `onnx/vision_model_quantized.onnx` (~89 MB), `onnx/text_model_quantized.onnx` (~65 MB), `vocab.json` y `merges.txt`. **La app los baja la primera vez** (permiso `INTERNET`, descarga con reanudación a `filesDir/clip/`; pide confirmación y avisa que conviene wifi). Se ejecuta con ONNX Runtime (`com.microsoft.onnxruntime:onnxruntime-android:1.19.2`).
     - **Idioma:** el CLIP original solo entiende inglés, así que la palabra se traduce del español al inglés con el traductor de ML Kit (`com.google.mlkit:translate:17.0.3`, baja su modelo de ~30 MB la primera vez y después anda sin internet). Si el traductor falla, `Dict.fallbackEnglish` usa un diccionario chico (unas 250 palabras) y, si la palabra no está, la prueba tal cual. El texto que se codifica es `"a photo of <inglés>"`.
     - **Huellas:** cada foto se convierte una sola vez en un vector de 512 números (lado corto a 224, recorte al centro, media/desvío de CLIP) y se guarda en `filesDir/clip_index.bin` (`ClipIndex`, ruta + tamaño + fecha + vector; se re-analiza si cambia tamaño o fecha). Buscar es multiplicar la huella del texto por las de las fotos (producto punto de vectores normalizados).
     - **Qué se muestra:** las fotos con parecido ≥ `max(Clip.ABS_MIN = 0,21, mejor - Clip.REL_BAND = 0,05)`, más las que tienen la palabra en el nombre. **Estos dos números no se pudieron probar (no hubo dónde compilar): si trae de más o de menos, ajustarlos en `Clip.kt`.** Es búsqueda por parecido, no exacta.
     - **Entradas y salidas del modelo:** el código usa los nombres de entrada que encuentra (`input_ids`, `attention_mask`, `pixel_values`) y toma la salida de 2 dimensiones con 512 valores, sin depender del nombre. Si la descarga o la carga del modelo fallan, `Clip.reset()` borra los archivos para que se vuelvan a bajar.
     - **Alcance:** en la principal busca en todas las fotos visibles, y dentro de una carpeta solo en esa carpeta. En el visor, en la lista que está viendo. Los resultados salen en la principal como grilla (`searchQuery`/`searchPaths` en `MainActivity`; desde el visor pasan por `App.pendingSearch` y el visor se cierra). Atrás o tocar una pestaña los saca.
     - **Flujo:** palabra → (primera vez) bajar modelo → traducir → analizar las fotos que falten con "Analizando fotos: n / total" (el botón pasa a "Ver lo encontrado", que corta y muestra lo que haya) → resultados. Videos: solo por nombre de archivo. Guarda el índice cada 50 fotos.
- El workflow `.github/workflows/build.yml` compila `assembleDebug` y sube `app-debug.apk` como artifact.
- `Scary_Zombie.ttf` ya está incluida en `app/src/main/assets/fonts/`.
- El icono se generó con `tools/make_icon.py` (Python + Pillow). Uso: `python3 tools/make_icon.py <carpeta res> <preview.png>`.

## Cosas para vigilar al probar en un teléfono

1. Permiso "Acceso a todos los archivos" (`MANAGE_EXTERNAL_STORAGE`): la app lo pide la primera vez; sin él no lista ni modifica nada.
2. Los 10 toques: se cuentan en `BaseActivity.dispatchTouchEvent` (cada toque a menos de 0,8 s del anterior). Los 9 primeros igual hacen su acción normal; revisar si molesta.
3. Videos: el reproductor es propio (`VideoView` + botón + barra) dentro de `ViewPager2`; probar pausa al cambiar de página y rotación.
4. Edición: trabaja con bitmap de hasta 4096 px de lado largo; guarda reemplazando o como copia; pierde EXIF. No edita imágenes animadas.
5. Duplicados: idénticos por tamaño + SHA-1; parecidos por dHash de 64 bits (distancia ≤ 5). Puede ser lento con miles de archivos; no hay caché.
6. Ocultar carpetas solo las esconde dentro de la app.
7. Mover una carpeta entera con `renameTo` es instantáneo en el mismo almacenamiento; entre almacenamientos copia y borra. Mover carpetas del sistema (por ejemplo DCIM/Camera) puede dar problemas con la app de cámara: probar con cuidado.
8. Barra de arriba: 4 botones de texto + 2 de icono en una línea. El texto se achica solo (`autoSizeTextType`, mínimo 7sp); con la fuente Scary_Zombie "Duplicados" es lo más ancho: mirar que se lea en pantallas angostas. Si no entra, bajar el padding o repartir los pesos.
9. Flechas de orden: la flecha "oscura" usa `z_arrow_dim` (#3F6B2A) sobre el fondo del botón (#1B2A19); si cuesta distinguirla, aclarar ese color.
10. Barra de selección: con carpetas elegidas hay 7 botones y con una foto elegida 8, todos con el mismo ancho; en pantallas muy angostas los iconos quedan chicos.
11. Si se baja a 1 o 2 carpetas por fila, las miniaturas de portada se piden a 720 px (más memoria).

12. Buscador (lo más riesgoso, sin probar): la primera vez baja ~155 MB + ~30 MB del traductor; el análisis de fotos con CLIP en el teléfono es lento (probablemente 0,1 a 0,5 s por foto; una galería grande tarda bastante). Revisar: que compile con ONNX Runtime y ML Kit Translate; que las URLs de Hugging Face descarguen (redirecciones, reanudación); que los resultados de "árbol", "auto", "sangre" tengan sentido y ajustar `ABS_MIN`/`REL_BAND`. Un APK debug incluye todas las ABI de ONNX Runtime (suma ~15 a 20 MB al APK).
13. Visor: ocho iconos iguales en una sola fila; en pantallas muy angostas quedan chicos (alto 44dp, `padding` 6dp).
14. Texto de toque largo: se muestra sobre el botón; si queda tapado por la barra del sistema, cambiar la posición en `Z.showHint`.

## Mapa del código (`app/src/main/java/com/pvm/zombiegallery/`)

| Archivo | Para qué sirve |
|---|---|
| `App.kt` | Estado global: contraseña (PBKDF2), carpetas ocultas, conteo de toques, fuente, orden elegido |
| `BaseActivity.kt` | Cuenta los toques de todas las pantallas |
| `MainActivity.kt` | Pestañas, selección múltiple y acciones |
| `GridAdapter.kt` | Cuadrícula de miniaturas, carpetas y encabezados |
| `ViewerActivity.kt` | Visor paginado, zoom, videos y acciones |
| `ZoomImageView.kt` | Zoom, arrastre y doble toque |
| `EditActivity.kt`, `CropView.kt` | Recortar, girar, voltear |
| `DuplicatesActivity.kt` | Búsqueda de duplicados y parecidos |
| `FileOps.kt` | Borrar, renombrar, mover, copiar, compartir, guardar imagen editada |
| `Repo.kt`, `Model.kt` | Lectura de fotos/videos (MediaStore) y modelos |
| `Z.kt` | Diálogos, contraseña (crear/verificar), info de archivos y de carpetas, carpeta destino, texto de toque largo en iconos |
| `Clip.kt` | Modelo CLIP: descarga, ONNX Runtime, traductor, tokenizador e índice de huellas (`ClipIndex`) |
| `Search.kt` | Buscador: diálogos y flujo (`Search`) y diccionario de respaldo (`Dict`) |
| `Settings.kt` | Menú del engranaje: protección, carpetas por fila, espacio entre portadas |
| `Img.kt` | Decodificación (ImageDecoder) y miniaturas (Glide) |

Recursos en `app/src/main/res/` (colores en `values/colors.xml`, estilos de botones en `values/themes.xml`).

## Cómo compilar

- En GitHub: subir todo el contenido a un repositorio; la pestaña Actions compila sola y deja `ZombieGallery-APK`.
- Local (si hay Android SDK): `./gradlew assembleDebug`.
