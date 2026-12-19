package com.pvm.zombiegallery

import android.app.Activity
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import java.io.File
import java.text.Normalizer
import java.util.concurrent.atomic.AtomicBoolean

// ---------------------------------------------------------------------------------
// Buscador por contenido con el modelo grande (ver Clip.kt).
// Flujo: pedir la palabra -> (primera vez) bajar el modelo -> traducir la palabra al inglés ->
// analizar las fotos que falten (queda guardado) -> mostrar las que más se parecen.
// Videos: solo se buscan por nombre de archivo.
// ---------------------------------------------------------------------------------

// Diccionario de respaldo: si el traductor no está disponible, se usa para pasar palabras
// comunes al inglés. Si la palabra no está, se usa tal cual.
object Dict {

    private val words = HashMap<String, List<String>>()

    init {
        // español (sin tildes) : etiquetas en inglés del modelo, separadas por coma
        val raw = """
arbol:tree,plant,woody plant,forest
arboles:tree
planta:plant,houseplant,flower,leaf
flor:flower,petal,plant
hoja:leaf,plant
pasto:grass,lawn
cesped:grass,lawn
bosque:forest,tree,jungle
selva:jungle,forest,tree
jardin:garden,yard,plant
montana:mountain,hill,mountainous
monte:mountain,hill
cielo:sky,cloud
nube:cloud,sky
sol:sun,sunlight,sunset
atardecer:sunset,sunrise,dusk
amanecer:sunrise,sunset,dawn
noche:night
luna:moon,night
mar:sea,ocean,wave,beach
oceano:ocean,sea,wave
playa:beach,sea,sand,coast
arena:sand,beach
agua:water,sea,lake,river,pond
lago:lake,water,pond
rio:river,water,stream
cascada:waterfall,water
nieve:snow,winter,ice
hielo:ice,snow,winter
desierto:desert,sand
isla:island,sea
auto:car,vehicle,automobile,wheel,tire,motor vehicle
autos:car
carro:car,vehicle,wheel
coche:car,vehicle,wheel
camioneta:car,truck,vehicle
vehiculo:vehicle,car,truck,bus,motorcycle
camion:truck,vehicle
colectivo:bus,vehicle
bondi:bus,vehicle
micro:bus,vehicle
omnibus:bus,vehicle
tren:train,locomotive,railway
moto:motorcycle,vehicle,scooter
motocicleta:motorcycle,vehicle
bici:bicycle,bike
bicicleta:bicycle,bike
rueda:wheel,tire
avion:airplane,aircraft,airliner,aviation
helicoptero:helicopter,aircraft
barco:boat,ship,watercraft,vessel
bote:boat,watercraft
velero:sailboat,boat
casa:house,home,building,cottage
edificio:building,skyscraper,architecture,tower
torre:tower,building
puente:bridge
calle:street,road,urban
ruta:road,highway
camino:road,path,trail
ciudad:city,skyline,urban,skyscraper
iglesia:church,place of worship,cathedral
castillo:castle,palace
techo:roof,building
ventana:window
puerta:door
habitacion:room,bedroom,interior design
cocina:kitchen
bano:bathroom
cama:bed,bedroom
sillon:couch,furniture,sofa
sofa:couch,furniture,sofa
silla:chair,furniture
mesa:table,furniture
mueble:furniture
perro:dog,puppy,canidae,pet
cachorro:puppy,dog
gato:cat,kitten,pet,felidae
gatito:kitten,cat
caballo:horse,mare,stallion
vaca:cattle,cow
toro:bull,cattle
oveja:sheep,livestock
cerdo:pig,livestock
pajaro:bird,beak,feather
ave:bird,beak
gallina:chicken,bird,livestock
pato:duck,bird
pez:fish,marine biology
pescado:fish,seafood
tiburon:shark,fish
insecto:insect,arthropod,bug
mariposa:butterfly,insect,moths and butterflies
abeja:bee,insect,honeybee
arana:spider,arachnid,arthropod
serpiente:snake,reptile
vibora:snake,reptile
lagarto:lizard,reptile
tortuga:turtle,reptile
rana:frog,amphibian
animal:animal,pet,wildlife,mammal,bird,fish
mascota:pet,dog,cat
persona:person,people,human,face,selfie,crowd
gente:people,crowd,person,social group
cara:face,head,selfie,smile
rostro:face,head,selfie
selfie:selfie,face
sonrisa:smile,face
nino:child,toddler,boy,baby
nina:child,girl,toddler
chico:boy,child
chica:girl
bebe:baby,infant,toddler
hombre:man,gentleman,beard
mujer:woman,girl,lady
barba:beard,facial hair
pelo:hair,hairstyle
cabello:hair,hairstyle
mano:hand,finger,arm
brazo:arm
pierna:leg
pie:foot,shoe
multitud:crowd,audience,social group
fiesta:party,event,fun,celebration
cumpleanos:birthday,party,cake,event
boda:wedding,bride,wedding dress,event
casamiento:wedding,bride,event
torta:cake,dessert,birthday cake
pastel:cake,dessert
comida:food,dish,meal,cuisine,fast food
plato:dish,food,meal,cuisine
pizza:pizza,fast food
hamburguesa:hamburger,fast food,junk food
fruta:fruit,natural foods
manzana:apple,fruit
banana:banana,fruit
naranja:orange,fruit,citrus
verdura:vegetable,natural foods
ensalada:salad,vegetable,dish
carne:meat,beef,steak,dish
asado:barbecue,grilling,meat
pan:bread,baked goods
helado:ice cream,dessert,frozen dessert
cafe:coffee,cup,drink
cerveza:beer,drink,alcohol
vino:wine,drink,wine glass
bebida:drink,beverage,juice
copa:glass,wine glass,drink
taza:cup,mug,coffee
vaso:glass,drink,cup
botella:bottle,drink
libro:book,publication
telefono:mobile phone,gadget,smartphone,phone
celular:mobile phone,gadget,smartphone
computadora:computer,laptop,personal computer,electronic device
compu:computer,laptop
notebook:laptop,computer
pantalla:screen,television,display device,computer monitor
television:television,screen
tele:television,screen
camara:camera,lens
reloj:clock,watch
lentes:glasses,sunglasses,eyewear
anteojos:glasses,eyewear
gafas:glasses,sunglasses,eyewear
sombrero:hat,cap,headgear
gorra:cap,hat,headgear
remera:t-shirt,clothing
camisa:shirt,clothing
ropa:clothing,fashion,dress,outerwear
vestido:dress,gown,clothing
zapato:shoe,footwear
zapatilla:shoe,sneakers,footwear
mochila:backpack,bag
bolso:bag,handbag
mascara:mask,costume
disfraz:costume,mask,fancy dress
juguete:toy,doll,stuffed toy
muneca:doll,toy
peluche:stuffed toy,toy,teddy bear
pelota:ball,sports equipment
futbol:football,soccer,ball,stadium
deporte:sports,sport venue,athletics,ball
estadio:stadium,sport venue,arena
musica:musical instrument,concert,guitar
guitarra:guitar,musical instrument
piano:piano,keyboard,musical instrument
concierto:concert,performance,stage,crowd
escenario:stage,concert,performance
arte:art,painting,sculpture,visual arts
pintura:painting,art,visual arts
dibujo:drawing,art,illustration,sketch
estatua:statue,sculpture,monument
escultura:sculpture,statue,art
monumento:monument,statue,landmark
cementerio:cemetery,grave,tomb
tumba:grave,cemetery,tomb
cruz:cross,symbol
calavera:skull,skeleton,bone
craneo:skull,bone
esqueleto:skeleton,bone,skull
hueso:bone,skeleton
fuego:fire,flame,bonfire,heat
llama:flame,fire
humo:smoke,fire
explosion:explosion,fire,smoke
tormenta:storm,cloud,thunderstorm,lightning
rayo:lightning,thunder,storm
lluvia:rain,water,drop
arcoiris:rainbow,sky
fuente:fountain,water
parque:park,garden,tree,grass
campo:field,grassland,meadow,pasture,rural
granja:farm,rural,field
vereda:sidewalk,road surface,street
auto:car,vehicle,automobile,wheel,tire,motor vehicle
foto:photograph,picture frame
captura:screenshot,text,font
texto:text,font,handwriting,document
documento:document,text,paper
papel:paper,document
dinero:money,cash,currency
moneda:coin,money,currency
herramienta:tool,hand tool,hardware
mapa:map,atlas
bandera:flag
globo:balloon,party
vela:candle,flame
navidad:christmas,christmas tree,christmas decoration,santa claus
regalo:gift,present
flores:flower,petal,plant
        """.trimIndent()
        for (line in raw.lines()) {
            val i = line.indexOf(':')
            if (i <= 0) continue
            val key = line.substring(0, i).trim()
            val vals = line.substring(i + 1).split(',').map { it.trim() }.filter { it.isNotEmpty() }
            words[key] = vals
        }
    }

    fun norm(s: String): String {
        val d = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
        return d.replace(Regex("\\p{Mn}+"), "").trim()
    }

    // Traducción de emergencia palabra por palabra.
    fun fallbackEnglish(query: String): String {
        val out = ArrayList<String>()
        for (w in norm(query).split(Regex("\\s+"))) {
            if (w.isEmpty()) continue
            var t: List<String>? = words[w]
            if (t == null && w.endsWith("es") && w.length > 4) t = words[w.dropLast(2)]
            if (t == null && w.endsWith("s") && w.length > 3) t = words[w.dropLast(1)]
            out.add(t?.firstOrNull() ?: w)
        }
        return out.joinToString(" ")
    }
}

object Search {

    // Pide la palabra y busca en las fotos de la lista (scope).
    fun start(act: Activity, scope: List<String>, onResult: (String, List<String>) -> Unit) {
        Z.askText(act, "Buscar", "", "Ej.: árbol, auto, perro, sangre", "Buscar") { q ->
            if (q.isBlank()) return@askText
            if (Clip.modelsPresent()) {
                execute(act, scope, q, onResult)
            } else {
                AlertDialog.Builder(act)
                    .setTitle("Bajar el modelo")
                    .setMessage(
                        "Para buscar por contenido hay que bajar el modelo de reconocimiento " +
                            "(unos 155 MB) y el traductor (unos 30 MB). Se hace una sola vez y conviene " +
                            "tener wifi. Después busca sin internet."
                    )
                    .setPositiveButton("Bajar") { _, _ -> execute(act, scope, q, onResult) }
                    .setNegativeButton("Cancelar", null)
                    .create().showZ()
            }
        }
    }

    private fun execute(act: Activity, scope: List<String>, q: String, onResult: (String, List<String>) -> Unit) {
        val tv = TextView(act)
        tv.textSize = 15f
        tv.setTextColor(act.resources.getColor(R.color.z_text, act.theme))
        tv.setPadding(Z.dp(act, 24), Z.dp(act, 20), Z.dp(act, 24), Z.dp(act, 8))
        tv.text = "Preparando…"
        val stop = AtomicBoolean(false)
        val dlg = AlertDialog.Builder(act)
            .setTitle("Buscando")
            .setView(tv)
            .setCancelable(false)
            .setNegativeButton("Cancelar") { _, _ -> stop.set(true) }
            .create()
        dlg.showZ()

        fun ui(block: () -> Unit) {
            App.main.post { if (!act.isFinishing && !act.isDestroyed) block() }
        }

        fun close(msg: String?) {
            ui {
                try {
                    dlg.dismiss()
                } catch (e: Exception) {
                }
                if (msg != null) Z.toast(act, msg)
            }
        }

        Thread {
            // 1. Modelo
            if (!Clip.modelsPresent()) {
                val ok = Clip.download({ m -> ui { tv.text = m } }, stop)
                if (!ok) {
                    close(if (stop.get()) "Cancelado" else "Se cortó la descarga. Volvé a buscar y sigue donde quedó")
                    return@Thread
                }
            }
            if (stop.get()) {
                close("Cancelado")
                return@Thread
            }

            // 2. Palabra en inglés y su huella
            ui { tv.text = "Preparando el traductor…\n(la primera vez baja unos 30 MB)" }
            val english = Clip.translate(q) ?: Dict.fallbackEnglish(q)
            ui { tv.text = "Preparando el modelo…" }
            val qv = Clip.embedText("a photo of $english")
            if (qv == null) {
                Clip.reset()
                close("No se pudo cargar el modelo. Volvé a buscar para bajarlo de nuevo")
                return@Thread
            }
            if (stop.get()) {
                close("Cancelado")
                return@Thread
            }

            // 3. Fotos que faltan analizar
            ClipIndex.load()
            val pending = scope.filter { !FileOps.isVideo(it) && !ClipIndex.has(it) }
            if (pending.isNotEmpty()) {
                ui { dlg.getButton(AlertDialog.BUTTON_NEGATIVE)?.text = "Ver lo encontrado" }
                var fails = 0
                var n = 0
                for (p in pending) {
                    if (stop.get()) break
                    val v = Clip.embedImage(p)
                    if (v != null) {
                        ClipIndex.put(p, v)
                        fails = 0
                    } else {
                        fails++
                    }
                    n++
                    if (fails >= 5) break
                    if (n % 3 == 0 || n == pending.size) {
                        val k = n
                        ui { tv.text = "Analizando fotos: $k / ${pending.size}\nLa primera vez tarda; después queda guardado." }
                    }
                    if (n % 50 == 0) ClipIndex.save()
                }
                ClipIndex.save()
                if (fails >= 5) {
                    Clip.reset()
                    close("No se pudieron analizar las fotos. Volvé a buscar para bajar el modelo de nuevo")
                    return@Thread
                }
            }

            // 4. Ranking por parecido, más las que tienen la palabra en el nombre
            val nq = Dict.norm(q)
            val scored = ArrayList<Pair<String, Float>>()
            var best = -1f
            for (p in scope) {
                val v = ClipIndex.get(p) ?: continue
                val s = Clip.dot(qv, v)
                scored.add(Pair(p, s))
                if (s > best) best = s
            }
            val limit = maxOf(Clip.ABS_MIN, best - Clip.REL_BAND)
            val found = LinkedHashSet<String>()
            for ((p, s) in scored) if (s >= limit) found.add(p)
            for (p in scope) if (nq.length >= 3 && Dict.norm(File(p).name).contains(nq)) found.add(p)

            ui {
                try {
                    dlg.dismiss()
                } catch (e: Exception) {
                }
                if (found.isEmpty()) {
                    Z.toast(act, "No encontré fotos con \"$q\"")
                } else {
                    onResult(q, found.toList())
                }
            }
        }.start()
    }
}
