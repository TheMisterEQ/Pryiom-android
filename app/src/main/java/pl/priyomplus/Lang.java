package pl.priyomplus;
import android.content.Context;
import java.util.*;
final class Lang {
 static final String[] IDS={"pl","en","ru","de","es"};
 static final String[] NAMES={"🇵🇱 Polski","🇬🇧 English","🇷🇺 Русский","🇩🇪 Deutsch","🇪🇸 Español"};
 static final Map<String,String[]> WORDS=new HashMap<>();
 static {WORDS.put("upcoming",new String[]{"Nadchodzące","Upcoming","Ближайшие","Bevorstehend","Próximas"});
WORDS.put("updated",new String[]{"Aktualizacja","Updated","Обновлено","Aktualisiert","Actualización"});
WORDS.put("schedule",new String[]{"Harmonogram","Schedule","Расписание","Zeitplan","Horario"});
WORDS.put("refresh",new String[]{"Odśwież","Refresh","Обновить","Aktualisieren","Actualizar"});
WORDS.put("search",new String[]{"Szukaj: stacja, kHz, tryb, UTC, QTH…","Search: station, kHz, mode, UTC, QTH…","Поиск: станция, кГц, режим, UTC, QTH…","Suche: Station, kHz, Modus, UTC, QTH…","Buscar: estación, kHz, modo, UTC, QTH…"});
WORDS.put("station",new String[]{"Stacja","Station","Станция","Station","Estación"});
WORDS.put("mode",new String[]{"Tryb","Mode","Режим","Modus","Modo"});
WORDS.put("countdown",new String[]{"Za","In","Через","In","En"});
WORDS.put("loading",new String[]{"Pobieranie…","Loading…","Загрузка…","Laden…","Cargando…"});
WORDS.put("error",new String[]{"Błąd pobierania","Download failed","Ошибка загрузки","Download fehlgeschlagen","Error de descarga"});
WORDS.put("cached",new String[]{"Dane zapisane","Cached data","Сохранённые данные","Gespeicherte Daten","Datos guardados"});
WORDS.put("permission",new String[]{"Brak zgody na dokładne alarmy","Exact alarm permission missing","Нет разрешения на точные будильники","Keine Berechtigung für genaue Alarme","Falta permiso para alarmas exactas"});
WORDS.put("now",new String[]{"TERAZ","NOW","СЕЙЧАС","JETZT","AHORA"});
WORDS.put("unknown",new String[]{"Nieznane QTH","Unknown QTH","Неизвестный QTH","Unbekannter QTH","QTH desconocido"});
WORDS.put("browser",new String[]{"Brak przeglądarki","No browser available","Нет браузера","Kein Browser verfügbar","No hay navegador"});
WORDS.put("notifications",new String[]{"Powiadomienia","Notifications","Уведомления","Benachrichtigungen","Notificaciones"});
WORDS.put("event",new String[]{"Tylko ta emisja","This transmission only","Только эта передача","Nur diese Sendung","Solo esta emisión"});
WORDS.put("allstation",new String[]{"Wszystkie emisje","All transmissions","Все передачи","Alle Sendungen","Todas las emisiones"});
WORDS.put("cancel",new String[]{"Anuluj","Cancel","Отмена","Abbrechen","Cancelar"});
WORDS.put("save",new String[]{"Zapisz","Save","Сохранить","Speichern","Guardar"});
WORDS.put("before60",new String[]{"1 godzinę przed emisją","1 hour before transmission","За 1 час до передачи","1 Stunde vor der Sendung","1 hora antes de la emisión"});
WORDS.put("before30",new String[]{"30 minut przed emisją","30 minutes before transmission","За 30 минут до передачи","30 Minuten vor der Sendung","30 minutos antes de la emisión"});
WORDS.put("before15",new String[]{"15 minut przed emisją","15 minutes before transmission","За 15 минут до передачи","15 Minuten vor der Sendung","15 minutos antes de la emisión"});
WORDS.put("before5",new String[]{"5 minut przed emisją","5 minutes before transmission","За 5 минут до передачи","5 Minuten vor der Sendung","5 minutos antes de la emisión"});
WORDS.put("start",new String[]{"W momencie rozpoczęcia emisji","At transmission start","В начале передачи","Bei Sendebeginn","Al inicio de la emisión"});
WORDS.put("start_short",new String[]{"Start emisji","Transmission start","Начало передачи","Sendebeginn","Inicio de emisión"});
WORDS.put("before",new String[]{"min przed emisją","min before transmission","мин до передачи","Min. vor der Sendung","min antes de la emisión"});
WORDS.put("filters",new String[]{"Filtry","Filters","Фильтры","Filter","Filtros"});
WORDS.put("all",new String[]{"Wszystkie","All","Все","Alle","Todas"});
WORDS.put("on",new String[]{"Aktywne","Enabled","Включены","Aktiv","Activas"});
WORDS.put("off",new String[]{"Nieaktywne","Disabled","Выключены","Inaktiv","Inactivas"});
WORDS.put("freq",new String[]{"Częstotliwość (kHz)","Frequency (kHz)","Частота (кГц)","Frequenz (kHz)","Frecuencia (kHz)"});
WORDS.put("time",new String[]{"Godzina UTC","UTC time","Время UTC","UTC-Zeit","Hora UTC"});
WORDS.put("from",new String[]{"Od","From","От","Von","Desde"});
WORDS.put("to",new String[]{"Do","To","До","Bis","Hasta"});
WORDS.put("apply",new String[]{"Zastosuj","Apply","Применить","Anwenden","Aplicar"});
WORDS.put("clear",new String[]{"Wyczyść","Clear","Сбросить","Zurücksetzen","Limpiar"});
WORDS.put("invalid",new String[]{"Nieprawidłowy zakres","Invalid range","Неверный диапазон","Ungültiger Bereich","Intervalo no válido"});
WORDS.put("language",new String[]{"Język","Language","Язык","Sprache","Idioma"});
WORDS.put("scan",new String[]{"Szukaj","Search","Поиск","Suche","Buscar"});
WORDS.put("channel",new String[]{"Emisje Priyom","Priyom transmissions","Передачи Priyom","Priyom-Sendungen","Emisiones Priyom"});
 }
 static int index(Context c){String id=Store.prefs(c).getString("language",null);if(id==null)id=Locale.getDefault().getLanguage();for(int i=0;i<IDS.length;i++)if(IDS[i].equals(id))return i;return 1;}
 static String get(Context c,String key){String[] a=WORDS.get(key);return a==null?key:a[index(c)];}
 static Locale locale(Context c){return Locale.forLanguageTag(IDS[index(c)]);}
 static String country(String name,Locale locale){String code=StationInfo.code(name);if(code.isEmpty())return name==null?"":name;return new Locale("",code).getDisplayCountry(locale)+(name!=null&&name.contains("?")?" (?)":"");}
 static String aliases(String name){if(name==null)return "";StringBuilder out=new StringBuilder(name).append(" ").append(StationInfo.code(name));for(String id:IDS)out.append(" ").append(country(name,Locale.forLanguageTag(id)));return out.toString();}
}
