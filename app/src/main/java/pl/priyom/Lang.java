package pl.priyom;
import android.content.Context;
import java.util.*;
final class Lang {
 static final String[] IDS={"pl","en","ru","de","es","uk"};
 static final String[] NAMES={"🇵🇱 Polski","🇬🇧 English","🇷🇺 Русский","🇩🇪 Deutsch","🇪🇸 Español","🇺🇦 Українська"};
 static final Map<String,String[]> WORDS=new HashMap<>();
 static {
WORDS.put("backup_import",new String[]{"Importuj","Import","Импорт","Importieren","Importar","Імпортувати"});
WORDS.put("backup_export",new String[]{"Eksportuj","Export","Экспорт","Exportieren","Exportar","Експортувати"});
WORDS.put("backup_working",new String[]{"Przetwarzanie archiwum…","Processing archive…","Обработка архива…","Archiv wird verarbeitet…","Procesando archivo…","Обробка архіву…"});
WORDS.put("backup_imported",new String[]{"Zaimportowano","Imported","Импортировано","Importiert","Importadas","Імпортовано"});
WORDS.put("backup_exported",new String[]{"Wyeksportowano wpisów","Entries exported","Экспортировано записей","Einträge exportiert","Entradas exportadas","Експортовано записів"});
WORDS.put("backup_skipped",new String[]{"Pominięto duplikaty","Duplicates skipped","Пропущено дубликатов","Duplikate übersprungen","Duplicados omitidos","Пропущено дублікатів"});
WORDS.put("backup_picker_error",new String[]{"Brak systemowego wyboru pliku","No system file picker","Нет системного выбора файла","Keine Dateiauswahl verfügbar","Selector de archivos no disponible","Немає системного вибору файлу"});
WORDS.put("backup_import_error",new String[]{"Nie udało się zaimportować. Archiwum pozostaje bez zmian.","Import failed. Archive unchanged.","Ошибка импорта. Архив не изменён.","Import fehlgeschlagen. Archiv unverändert.","Error de importación. Archivo sin cambios.","Помилка імпорту. Архів не змінено."});
WORDS.put("backup_export_error",new String[]{"Nie udało się zapisać kopii archiwum","Could not save archive backup","Не удалось сохранить копию архива","Archivsicherung fehlgeschlagen","No se pudo guardar la copia","Не вдалося зберегти копію архіву"});
WORDS.put("elapsed_since_end",new String[]{"Czas od zakończenia","Time since end","Время после конца","Zeit seit Ende","Tiempo desde el fin","Час після завершення"});
WORDS.put("future_tab",new String[]{"Przyszłe","Upcoming","Будущие","Bevorstehend","Próximas","Майбутні"});
WORDS.put("completed_tab",new String[]{"Zakończone","Completed","Завершённые","Beendet","Finalizadas","Завершені"});
WORDS.put("archive_short",new String[]{"Archiwum","Archive","Архив","Archiv","Archivo","Архів"});
WORDS.put("completed_empty",new String[]{"Brak zakończonych emisji","No completed transmissions","Нет завершённых передач","Keine beendeten Sendungen","No hay emisiones finalizadas","Немає завершених передач"});
WORDS.put("future_empty",new String[]{"Brak przyszłych emisji","No upcoming transmissions","Нет будущих передач","Keine bevorstehenden Sendungen","No hay próximas emisiones","Немає майбутніх передач"});
WORDS.put("archive_tab",new String[]{"Archiwum transmisji","Transmission Archive","Архив передач","Sendungsarchiv","Archivo de transmisiones","Архів передач"});
WORDS.put("archive_search",new String[]{"Szukaj w archiwum…","Search archive…","Поиск в архиве…","Archiv durchsuchen…","Buscar en el archivo…","Пошук в архіві…"});
WORDS.put("saved_count",new String[]{"Zapisane","Saved","Сохранено","Gespeichert","Guardadas","Збережено"});
WORDS.put("archive_empty",new String[]{"Brak zapisanych emisji","No saved transmissions","Нет сохранённых передач","Keine gespeicherten Sendungen","No hay transmisiones guardadas","Немає збережених передач"});
WORDS.put("archive_no_results",new String[]{"Brak pasujących transmisji","No matching transmissions","Нет подходящих передач","Keine passenden Sendungen","No hay transmisiones coincidentes","Немає відповідних передач"});
WORDS.put("archive_add",new String[]{"Dodaj do archiwum","Add to archive","Добавить в архив","Zum Archiv hinzufügen","Añadir al archivo","Додати до архіву"});
WORDS.put("archive_edit",new String[]{"Edytuj","Edit","Редактировать","Bearbeiten","Editar","Редагувати"});
WORDS.put("archive_delete",new String[]{"Usuń z archiwum","Remove from archive","Удалить из архива","Aus Archiv entfernen","Eliminar del archivo","Видалити з архіву"});
WORDS.put("archive_confirm",new String[]{"Usunąć ten wpis? Operacji nie można cofnąć.","Remove this entry? This cannot be undone.","Удалить запись? Это действие необратимо.","Eintrag löschen? Dies kann nicht rückgängig gemacht werden.","¿Eliminar esta entrada? No se puede deshacer.","Видалити запис? Цю дію неможливо скасувати."});
WORDS.put("archive_added",new String[]{"Dodano do archiwum transmisji","Added to transmission archive","Добавлено в архив передач","Zum Sendungsarchiv hinzugefügt","Añadida al archivo de transmisiones","Додано до архіву передач"});
WORDS.put("archive_saved",new String[]{"Zapisano zmiany","Changes saved","Изменения сохранены","Änderungen gespeichert","Cambios guardados","Зміни збережено"});
WORDS.put("archive_deleted",new String[]{"Usunięto z archiwum","Removed from archive","Удалено из архива","Aus Archiv entfernt","Eliminada del archivo","Видалено з архіву"});
WORDS.put("archive_error",new String[]{"Błąd zapisu lub odczytu archiwum","Archive read/write error","Ошибка чтения или записи архива","Archiv-Lese-/Schreibfehler","Error de lectura o escritura del archivo","Помилка читання або запису архіву"});
WORDS.put("target",new String[]{"Target (ID)","Target (ID)","Target (ID)","Target (ID)","Target (ID)","Target (ID)"});
WORDS.put("group_count",new String[]{"Liczba grup (GC)","Group Count (GC)","Число групп (GC)","Gruppenanzahl (GC)","Número de grupos (GC)","Кількість груп (GC)"});
WORDS.put("message",new String[]{"Wiadomość","Message","Сообщение","Nachricht","Mensaje","Повідомлення"});
WORDS.put("message_hint",new String[]{"Wpisz odebraną wiadomość…","Enter received message…","Введите принятое сообщение…","Empfangene Nachricht eingeben…","Introduce el mensaje recibido…","Введіть прийняте повідомлення…"});
WORDS.put("invalid_gc",new String[]{"Wpisz liczbę grup","Enter the group count","Введите число групп","Gruppenanzahl eingeben","Introduce el número de grupos","Введіть кількість груп"});
WORDS.put("delete",new String[]{"Usuń","Delete","Удалить","Löschen","Eliminar","Видалити"});
WORDS.put("close",new String[]{"Zamknij","Close","Закрыть","Schließen","Cerrar","Закрити"});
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
