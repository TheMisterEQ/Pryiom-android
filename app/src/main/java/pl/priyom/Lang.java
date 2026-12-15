package pl.priyom;
import android.content.Context;
import java.util.*;
final class Lang {
 static final String[] IDS={"pl","en","ru","de","es","uk"};
 static final String[] NAMES={"🇵🇱 Polski","🇬🇧 English","🇷🇺 Русский","🇩🇪 Deutsch","🇪🇸 Español","🇺🇦 Українська"};
 static final Map<String,String[]> WORDS=new HashMap<>();
 static {
WORDS.put("clear_search",new String[]{"Wyczyść wyszukiwanie","Clear search","Очистить поиск","Suche löschen","Borrar búsqueda","Очистити пошук"});
WORDS.put("global_on",new String[]{"Powiadomienia globalne włączone","Global notifications enabled","Все уведомления включены","Globale Benachrichtigungen aktiviert","Notificaciones globales activadas","Глобальні сповіщення увімкнено"});
WORDS.put("global_off",new String[]{"Powiadomienia globalne wyłączone","Global notifications disabled","Все уведомления выключены","Globale Benachrichtigungen deaktiviert","Notificaciones globales desactivadas","Глобальні сповіщення вимкнено"});
WORDS.put("upcoming",new String[]{"Nadchodzące","Upcoming","Ближайшие","Bevorstehend","Próximas","Найближчі"});
WORDS.put("updated",new String[]{"Aktualizacja","Updated","Обновлено","Aktualisiert","Actualización","Оновлено"});
WORDS.put("schedule",new String[]{"Harmonogram","Schedule","Расписание","Zeitplan","Horario","Розклад"});
WORDS.put("refresh",new String[]{"Odśwież","Refresh","Обновить","Aktualisieren","Actualizar","Оновити"});
WORDS.put("search",new String[]{"Szukaj: stacja, kHz, tryb, UTC, QTH…","Search: station, kHz, mode, UTC, QTH…","Поиск: станция, кГц, режим, UTC, QTH…","Suche: Station, kHz, Modus, UTC, QTH…","Buscar: estación, kHz, modo, UTC, QTH…","Пошук: станція, кГц, режим, UTC, QTH…"});
WORDS.put("station",new String[]{"Stacja","Station","Станция","Station","Estación","Станція"});
WORDS.put("mode",new String[]{"Tryb","Mode","Режим","Modus","Modo","Режим"});
WORDS.put("countdown",new String[]{"Start za","Starts in","Старт через","Start in","Inicio en","Початок через"});
WORDS.put("loading",new String[]{"Pobieranie…","Loading…","Загрузка…","Laden…","Cargando…","Завантаження…"});
WORDS.put("error",new String[]{"Błąd pobierania","Download failed","Ошибка загрузки","Download fehlgeschlagen","Error de descarga","Помилка завантаження"});
WORDS.put("cached",new String[]{"Dane zapisane","Cached data","Сохранённые данные","Gespeicherte Daten","Datos guardados","Збережені дані"});
WORDS.put("permission",new String[]{"Alarmy mogą się opóźniać • przytrzymaj globalny dzwonek","Alarms may be delayed • hold the global bell","Напоминания могут задерживаться • удерживайте общий звонок","Alarme können verspätet sein • globales Glockensymbol halten","Los avisos pueden retrasarse • mantén pulsado el timbre global","Сповіщення можуть запізнюватися • утримуйте загальний дзвінок"});
WORDS.put("now",new String[]{"TERAZ","NOW","СЕЙЧАС","JETZT","AHORA","ЗАРАЗ"});
WORDS.put("unknown",new String[]{"Nieznane QTH","Unknown QTH","Неизвестный QTH","Unbekannter QTH","QTH desconocido","Невідомий QTH"});
WORDS.put("browser",new String[]{"Brak przeglądarki","No browser available","Нет браузера","Kein Browser verfügbar","No hay navegador","Немає браузера"});
WORDS.put("notifications",new String[]{"Powiadomienia","Notifications","Уведомления","Benachrichtigungen","Notificaciones","Сповіщення"});
WORDS.put("event",new String[]{"Tylko ta emisja","This transmission only","Только эта передача","Nur diese Sendung","Solo esta emisión","Лише ця передача"});
WORDS.put("allstation",new String[]{"Wszystkie emisje","All transmissions","Все передачи","Alle Sendungen","Todas las emisiones","Усі передачі"});
WORDS.put("cancel",new String[]{"Anuluj","Cancel","Отмена","Abbrechen","Cancelar","Скасувати"});
WORDS.put("save",new String[]{"Zapisz","Save","Сохранить","Speichern","Guardar","Зберегти"});
WORDS.put("before60",new String[]{"1 godzinę przed emisją","1 hour before transmission","За 1 час до передачи","1 Stunde vor der Sendung","1 hora antes de la emisión","За 1 годину до передачі"});
WORDS.put("before30",new String[]{"30 minut przed emisją","30 minutes before transmission","За 30 минут до передачи","30 Minuten vor der Sendung","30 minutos antes de la emisión","За 30 хвилин до передачі"});
WORDS.put("before15",new String[]{"15 minut przed emisją","15 minutes before transmission","За 15 минут до передачи","15 Minuten vor der Sendung","15 minutos antes de la emisión","За 15 хвилин до передачі"});
WORDS.put("before5",new String[]{"5 minut przed emisją","5 minutes before transmission","За 5 минут до передачи","5 Minuten vor der Sendung","5 minutos antes de la emisión","За 5 хвилин до передачі"});
WORDS.put("start",new String[]{"W momencie rozpoczęcia emisji","At transmission start","В начале передачи","Bei Sendebeginn","Al inicio de la emisión","На початку передачі"});
WORDS.put("start_short",new String[]{"Start emisji","Transmission start","Начало передачи","Sendebeginn","Inicio de emisión","Початок передачі"});
WORDS.put("before",new String[]{"min przed emisją","min before transmission","мин до передачи","Min. vor der Sendung","min antes de la emisión","хв до передачі"});
WORDS.put("filters",new String[]{"Filtry","Filters","Фильтры","Filter","Filtros","Фільтри"});
WORDS.put("all",new String[]{"Wszystkie","All","Все","Alle","Todas","Усі"});
WORDS.put("on",new String[]{"Aktywne","Enabled","Включены","Aktiv","Activas","Увімкнені"});
WORDS.put("off",new String[]{"Nieaktywne","Disabled","Выключены","Inaktiv","Inactivas","Вимкнені"});
WORDS.put("freq",new String[]{"Częstotliwość (kHz)","Frequency (kHz)","Частота (кГц)","Frequenz (kHz)","Frecuencia (kHz)","Частота (кГц)"});
WORDS.put("time",new String[]{"Godzina UTC","UTC time","Время UTC","UTC-Zeit","Hora UTC","Час UTC"});
WORDS.put("from",new String[]{"Od","From","От","Von","Desde","Від"});
WORDS.put("to",new String[]{"Do","To","До","Bis","Hasta","До"});
WORDS.put("apply",new String[]{"Zastosuj","Apply","Применить","Anwenden","Aplicar","Застосувати"});
WORDS.put("clear",new String[]{"Wyczyść","Clear","Сбросить","Zurücksetzen","Limpiar","Очистити"});
WORDS.put("invalid",new String[]{"Nieprawidłowy zakres","Invalid range","Неверный диапазон","Ungültiger Bereich","Intervalo no válido","Неправильний діапазон"});
WORDS.put("language",new String[]{"Język","Language","Язык","Sprache","Idioma","Мова"});
WORDS.put("scan",new String[]{"Szukaj","Search","Поиск","Suche","Buscar","Пошук"});
WORDS.put("channel",new String[]{"Emisje Priyom","Priyom transmissions","Передачи Priyom","Priyom-Sendungen","Emisiones Priyom","Передачі Priyom"});
 }
 static int index(Context c){String id=Store.prefs(c).getString("language",null);if(id==null)id=Locale.getDefault().getLanguage();for(int i=0;i<IDS.length;i++)if(IDS[i].equals(id))return i;return 1;}
 static String get(Context c,String key){String[] a=WORDS.get(key);return a==null?key:a[index(c)];}
 static Locale locale(Context c){return Locale.forLanguageTag(IDS[index(c)]);}
 static String country(String name,Locale locale){String code=StationInfo.code(name);if(code.isEmpty())return name==null?"":name;return new Locale("",code).getDisplayCountry(locale)+(name!=null&&name.contains("?")?" (?)":"");}
 static String aliases(String name){if(name==null)return "";StringBuilder out=new StringBuilder(name).append(" ").append(StationInfo.code(name));for(String id:IDS)out.append(" ").append(country(name,Locale.forLanguageTag(id)));return out.toString();}
}
