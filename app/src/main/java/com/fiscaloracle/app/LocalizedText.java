package com.fiscaloracle.app;

import java.util.HashMap;
import java.util.Map;

/** Stable Russian source keys keep old receipt labels recognizable in every UI language. */
final class LocalizedText {
    private static final Map<String, String[]> VALUES = new HashMap<>();
    private LocalizedText() {}

    static String translate(AppLanguage language, String source) {
        if (language == AppLanguage.RUSSIAN) return source;
        int start = 0, end = source.length();
        while (start < end && Character.isWhitespace(source.charAt(start))) start++;
        while (end > start && Character.isWhitespace(source.charAt(end - 1))) end--;
        String key = source.substring(start, end);
        if (key.startsWith("/ ")) return source.substring(0, start) + "/ "
                + translate(language, key.substring(2)) + source.substring(end);
        String[] pair = VALUES.get(key);
        return pair == null ? source : source.substring(0, start)
                + pair[language == AppLanguage.ENGLISH ? 0 : 1] + source.substring(end);
    }

    private static void add(String russian, String english, String ukrainian) {
        VALUES.put(russian, new String[]{english, ukrainian});
    }

    static {
        add("ОТКАЗ", "DECLINED", "ВІДМОВА");
        add("ВОЗВРАТ", "REFUND", "ПОВЕРНЕННЯ");
        add("ИЗ БУДУЩЕГО", "FROM THE FUTURE", "З МАЙБУТНЬОГО");
        add("СЛУЖЕБНО", "OFFICIAL", "СЛУЖБОВО");
        add("СЕКРЕТНО", "CLASSIFIED", "ТАЄМНО");
        add("диван уже авторизован", "the sofa is already authorized", "диван уже авторизовано");
        add("внутренний лимит драматизма исчерпан", "your daily drama limit has been reached", "внутрішній ліміт драматизму вичерпано");
        add("операция требует меньше героизма", "this transaction requires less heroism", "операція потребує менше героїзму");
        add("баланс тревоги временно отрицательный", "your anxiety balance is temporarily negative", "баланс тривоги тимчасово від'ємний");
        add("система не нашла подтверждения панике", "the system found no reason to panic", "система не знайшла підстав для паніки");
        add("пользователь слишком давно не ел", "the user has not eaten in too long", "користувач надто давно не їв");
        add("срок действия сомнений истек", "your doubts have expired", "термін дії сумнівів минув");
        add("операция выглядит важнее, чем является", "this transaction looks more important than it is", "операція здається важливішою, ніж є");
        add("Завтрашняя версия тебя просит не спорить с очевидным.", "Tomorrow's you asks you not to argue with the obvious.", "Завтрашня версія тебе просить не сперечатися з очевидним.");
        add("Через несколько дней эта проблема станет короче на один глубокий вдох.", "In a few days this problem will be one deep breath smaller.", "За кілька днів ця проблема стане коротшою на один глибокий вдих.");
        add("Будущее сообщает: часть тревоги была куплена без необходимости.", "The future reports: some of that anxiety was an unnecessary purchase.", "Майбутнє повідомляє: частину тривоги придбали без потреби.");
        add("Один случайный поворот окажется не ошибкой, а короткой дорогой.", "One unexpected turn will turn out to be a shortcut, not a mistake.", "Один випадковий поворот виявиться не помилкою, а коротким шляхом.");
        add("Позднее ты поймешь, что сегодня сделал больше, чем заметил.", "Later you will realize you did more today than you noticed.", "Згодом ти зрозумієш: сьогодні зроблено більше, ніж здавалося.");
        add("Будущее просит сохранить чек и не делать выводы на пустой батарее.", "The future asks you to keep the receipt and avoid decisions on an empty battery.", "Майбутнє просить зберегти чек і не робити висновків із порожньою батареєю.");
        add("Один ответ придет позже, но зато без лишнего шума.", "One answer will arrive later, but without the extra noise.", "Одна відповідь прийде пізніше, зате без зайвого шуму.");
        add("Скоро выяснится, что план Б был не запасным, а нормальным.", "Soon you will discover that plan B was not a backup, just a good plan.", "Невдовзі з'ясується, що план Б був не запасним, а цілком нормальним.");
        add("зафиксирован факт движения вперед", "progress recorded", "рух уперед зафіксовано");
        add("пользователь продолжает функционировать", "user still operational", "користувач досі працює");
        add("самокритика превышала рекомендованную дозировку", "self-criticism overdose", "передоз самокритики");
        add("день признан странным, но пригодным", "odd but usable day", "день дивний, але годиться");
        add("внутренняя комиссия разрешила паузу", "break approved", "перерву схвалено");
        add("прогресс обнаружен в малой упаковке", "travel-size progress", "прогрес у мініупаковці");
        add("план принят с пометкой 'как получится'", "plan: see how it goes", "план схвалено: «як вийде»");
        add("тревога отправлена на дополнительную проверку", "anxiety under review", "тривога на перевірці");
        add("[ЗАСЕКРЕЧЕНО]", "[CLASSIFIED]", "[ЗАСЕКРЕЧЕНО]");
        add("[СКРЫТО ДО ВЕЧЕРА]", "[HIDDEN UNTIL EVENING]", "[ПРИХОВАНО ДО ВЕЧОРА]");
        add("[НЕДОСТАТОЧНО ДОСТУПА]", "[ACCESS DENIED]", "[НЕДОСТАТНЬО ДОСТУПУ]");
        add("[РАЗДЕЛ ЗАМЯТ]", "[SECTION CRUMPLED]", "[РОЗДІЛ ЗІМ'ЯТО]");
        add("[ЧЕК ЧАСТИЧНО ПОВРЕЖДЕН]", "[RECEIPT PARTLY DAMAGED]", "[ЧЕК ЧАСТКОВО ПОШКОДЖЕНО]");
        add("[ДАННЫЕ УШЛИ НА ОБЕД]", "[DATA OUT TO LUNCH]", "[ДАНІ ПІШЛИ НА ОБІД]");
        add("[СТРОКА ПЕРЕЖИВАЕТ]", "[LINE IS WORRIED]", "[РЯДОК ХВИЛЮЄТЬСЯ]");
        add("[ИНФОРМАЦИЯ НЕ ГОТОВА]", "[INFORMATION NOT READY]", "[ІНФОРМАЦІЯ НЕ ГОТОВА]");
        add("Архив чеков", "Receipt archive", "Архів чеків");
        add("Архив с собой", "Archive transfer", "Архів із собою");
        add("Сохранить в файл", "Save to file", "Зберегти у файл");
        add("Открыть файл", "Open file", "Відкрити файл");
        add("Файл JSON не зашифрован. Все, у кого есть доступ к файлу, смогут прочитать весь архив.",
                "The JSON file is not encrypted. Anyone with access to it can read your entire archive.",
                "Файл JSON не зашифровано. Кожен, хто має до нього доступ, зможе прочитати весь архів.");
        add("В нём будут тексты чеков, языки и даты, избранное, отменённые позиции, отметки, находки и значок.",
                "It includes receipt texts, languages and dates, favorites, canceled items, forecast ratings, discoveries and your badge.",
                "У ньому будуть тексти чеків, мови й дати, обране, скасовані позиції, відмітки, знахідки та значок.");
        add("Разрешения и напоминания не переносятся. Выберите надёжное место для файла.",
                "Permissions and reminders stay on this device. Choose a safe place for the file.",
                "Дозволи й нагадування не переносяться. Виберіть безпечне місце для файлу.");
        add("Продолжить", "Continue", "Продовжити");
        add("Сохраняем архив…", "Saving archive…", "Зберігаємо архів…");
        add("Архив сохранён в файл", "Archive saved to file", "Архів збережено у файл");
        add("Проверяем архив…", "Checking archive…", "Перевіряємо архів…");
        add("Объединить архивы?", "Merge archives?", "Об’єднати архіви?");
        add("Новых чеков:", "New receipts:", "Нових чеків:");
        add("Дубликатов:", "Duplicates:", "Дублікатів:");
        add("Конфликтов:", "Conflicts:", "Конфліктів:");
        add("Добавим новые чеки и находки. Дубликаты пропустим.",
                "New receipts and discoveries will be added. Duplicates will be skipped.",
                "Додамо нові чеки й знахідки. Дублікати пропустимо.");
        add("При конфликте сохраним данные на этом телефоне. Чек дня не изменится.",
                "If records conflict, this phone’s copy wins. Your daily receipt won’t change.",
                "У разі конфлікту збережемо дані на цьому телефоні. Чек дня не зміниться.");
        add("Объединить", "Merge", "Об’єднати");
        add("Объединяем архивы…", "Merging archives…", "Об’єднуємо архіви…");
        add("Добавлено чеков:", "Receipts added:", "Додано чеків:");
        add("Не удалось открыть системный выбор файла.",
                "Could not open the file picker.", "Не вдалося відкрити вікно вибору файлу.");
        add("Не удалось сохранить файл. Проверьте место и доступ к папке.",
                "Could not save the file. Check available space and folder access.",
                "Не вдалося зберегти файл. Перевірте вільне місце й доступ до папки.");
        add("Не удалось проверить файл. Выберите неповреждённый архив Оракула в формате JSON.",
                "Could not verify this file. Select a valid Fiscal Oracle JSON archive.",
                "Не вдалося перевірити файл. Виберіть неушкоджений архів Оракула у форматі JSON.");
        add("Эта версия архива не поддерживается. Проверьте обновления приложения.",
                "This archive version isn’t supported. Check for app updates.",
                "Ця версія архіву не підтримується. Перевірте наявність оновлень застосунку.");
        add("Не удалось объединить архивы. Заново откройте файл и проверьте изменения.",
                "Could not merge archives. Reopen the file and review the changes.",
                "Не вдалося об’єднати архіви. Відкрийте файл знову й перевірте зміни.");
        add("Сбылось?", "Did it come true?", "Збулося?");
        add("Сбылось", "Came true", "Збулося");
        add("Почти", "Almost", "Майже");
        add("Мимо кассы", "Way off", "Повз касу");
        add("Убрать отметку", "Remove mark", "Прибрати відмітку");
        add("Закрытие смены", "Shift close", "Закриття зміни");
        add("Недельный Z-отчёт", "Weekly Z-report", "Тижневий Z-звіт");
        add("Предыдущая неделя", "Previous week", "Попередній тиждень");
        add("Следующая неделя", "Next week", "Наступний тиждень");
        add("Дней с чеком", "Days with a receipt", "Днів із чеком");
        add("Бонусные чеки", "Bonus receipts", "Бонусні чеки");
        add("Аномалии", "Anomalies", "Аномалії");
        add("Пока нет отметок", "No marks yet", "Ще немає відміток");
        add("На этой неделе чеков нет", "No receipts this week", "Цього тижня чеків немає");
        add("Настройки", "Settings", "Налаштування");
        add("Магазины судьбы", "Shops of Fate", "Магазини долі");
        add("Только для новых чеков. Пример не сохраняется.", "New receipts only. This preview isn’t saved.",
                "Лише для нових чеків. Зразок не зберігається.");
        add("Выбрать", "Select", "Вибрати");
        add("ОБРАЗЕЦ", "SAMPLE", "ЗРАЗОК");
        add("Классический", "Classic", "Класичний");
        add("Киоск надежды", "Hope Kiosk", "Кіоск надії");
        add("+ H-01 · ВЕРЮ В ТЕБЯ +", "+ H-01 · I BELIEVE IN YOU +", "+ H-01 · ВІРЮ В ТЕБЕ +");
        add("Лучик", "Ray", "Промінь");
        add("Тепло", "Warmth", "Тепло");
        add("Весна", "Spring", "Весна");
        add("Сдачу надеждой оставь себе.", "Keep the change in hope.", "Решту надії залиш собі.");
        add("Бюро странных решений", "Bureau of Odd Decisions", "Бюро дивних рішень");
        add("[ B-02 · СОГЛАСОВАНО ]", "[ B-02 · APPROVED ]", "[ B-02 · ПОГОДЖЕНО ]");
        add("Инспектор Пауза", "Inspector Pause", "Інспектор Пауза");
        add("Мистер План Б", "Mr. Plan B", "Пан План Б");
        add("Архивариус", "Archivist", "Архіваріус");
        add("Второй экземпляр забрала судьба.", "Fate kept the second copy.", "Другий примірник забрала доля.");
        add("Круглосуточный отдел случайностей", "24/7 Department of Chance", "Цілодобовий відділ випадковостей");
        add("Полночь", "Midnight", "Північ");
        add("Неон", "Neon", "Неон");
        add("Ночная смена", "Night Shift", "Нічна зміна");
        add("Заходи в любое время. Мы не спим.", "Come by anytime. We never sleep.", "Заходь будь-коли. Ми не спимо.");
        add("Новогодняя лавка", "New Year Shop", "Новорічна крамниця");
        add("* Y-04 · С НОВЫМ ГОДОМ *", "* Y-04 · HAPPY NEW YEAR *", "* Y-04 · З НОВИМ РОКОМ *");
        add("Мандаринка", "Clementine", "Мандаринка");
        add("Снежок", "Snowball", "Сніжок");
        add("Пан Гирлянда", "Mr. Twinkle", "Пан Гірлянда");
        add("Сдача — горсть конфетти.", "Your change is a handful of confetti.", "Решта — жменя конфеті.");
        add("Чек желаний", "Wish receipt", "Чек бажань");
        add("ИТОГО: одно заветное желание", "TOTAL: one heartfelt wish", "РАЗОМ: одне заповітне бажання");
        add("ОПЛАТА: искра надежды", "PAYMENT: a spark of hope", "ОПЛАТА: іскра надії");
        add("Загадай желание и сохрани чек.", "Make a wish and keep the receipt.", "Загадай бажання та збережи чек.");
        add("Праздничная касса, новые товары и отдельный чек желаний. Сменить магазин можно в настройках.",
                "A festive till, seasonal items and a separate wish receipt. Switch shops anytime in Settings.",
                "Святкова каса, нові товари й окремий чек бажань. Змінити магазин можна в налаштуваннях.");
        add("Не сейчас", "Not now", "Не зараз");
        add("Мандариновый снег", "Clementine snow", "Мандариновий сніг");
        add("Карманная ёлка", "Pocket fir tree", "Кишенькова ялинка");
        add("Тёплая гирлянда", "Warm fairy lights", "Тепла гірлянда");
        add("Звезда в подарок", "A star for you", "Зірка в подарунок");
        add("В новом году найдётся время для себя.", "The new year will bring time for yourself.", "У новому році знайдеться час для себе.");
        add("Впереди тёплый вечер с любимой музыкой.", "A cozy evening with your favorite music awaits.", "Попереду теплий вечір з улюбленою музикою.");
        add("Ежедневное напоминание", "Daily reminder", "Щоденне нагадування");
        add("Время", "Time", "Час");
        add("Уведомления отключены · Настройки Android", "Notifications off · Android settings", "Сповіщення вимкнено · Налаштування Android");
        add("Местное время. Android может доставить уведомление чуть позже.",
                "Local time. Android may deliver the reminder a little later.",
                "Місцевий час. Android може доставити нагадування трохи пізніше.");
        add("ВИДЖЕТ", "WIDGET", "ВІДЖЕТ");
        add("Добавь виджет на главный экран. После печати он покажет предсказание из чека дня.",
                "Add the widget to your home screen. Once you print your daily receipt, its forecast will appear there.",
                "Додай віджет на головний екран. Після друку він покаже передбачення з чека дня.");
        add("Чек дня", "Daily receipt", "Чек дня");
        add("Касса открыта. Загляни за предсказанием дня.",
                "The register is open. Stop by for today’s forecast.",
                "Каса відкрита. Зазирни за передбаченням дня.");
        add("ФИСКАЛЬНЫЙ ОРАКУЛ", "FISCAL ORACLE", "ФІСКАЛЬНИЙ ОРАКУЛ");
        add("ТЕРМИНАЛ ПРЕДСКАЗАНИЙ", "FORECAST TERMINAL", "ТЕРМІНАЛ ПЕРЕДБАЧЕНЬ");
        add("ОТОРВАТЬ ЧЕК  →", "TEAR OFF RECEIPT  →", "ВІДІРВАТИ ЧЕК  →");
        add("Оторвать чек. Проведите вправо или нажмите. Чек останется в архиве.", "Tear off receipt. Swipe right or tap. The receipt stays in the archive.", "Відірвати чек. Проведіть праворуч або натисніть. Чек залишиться в архіві.");
        add("Пробить чек дня", "Print daily receipt", "Пробити чек дня");
        add("Спроси кассу", "Ask the register", "Запитай касу");
        add("Без лимита", "Unlimited", "Без ліміту");
        add("По сезону", "Seasonal auto", "За сезоном");
        add("С 1 декабря по 14 января — Новогодняя лавка, в остальное время — классический магазин.", "Dec 1–Jan 14: New Year Shop. Otherwise: Classic.", "З 1 грудня до 14 січня — Новорічна крамниця, решту часу — класичний магазин.");
        add("Загадай вопрос, на который можно ответить «да» или «нет». Вводить его не нужно.",
                "Think of a yes or no question. No need to type it.",
                "Загадай питання, на яке можна відповісти «так» чи «ні». Вводити його не потрібно.");
        add("Пробить ответ", "Print answer", "Пробити відповідь");
        add("печатаю ответ", "printing answer", "друкую відповідь");
        add("Случай", "Chance", "Випадок");
        add("Ответ", "Answer", "Відповідь");
        add("ОТВЕТ", "ANSWER", "ВІДПОВІДЬ");
        add("ОТВЕТ:", "ANSWER:", "ВІДПОВІДЬ:");
        add("ДА", "YES", "ТАК");
        add("НЕТ", "NO", "НІ");
        add("ПОЗЖЕ", "LATER", "ПІЗНІШЕ");
        add("Это шутка, а не совет.", "Just a joke, not advice.", "Це жарт, а не порада.");
        add("Улыбка уже в пакете.", "A smile is already in the bag.", "Усмішка вже в пакеті.");
        add("Касса сняла с тебя одну лишнюю заботу.", "The register took one worry off your list.",
                "Каса зняла з тебе один зайвий клопіт.");
        add("Касса бережёт твоё место.", "The register is saving your spot.", "Каса береже твоє місце.");
        add("ОХРАНА, ОТМЕНА!", "SECURITY, CANCEL IT!", "ОХОРОНО, СКАСУВАННЯ!");
        add("Поделиться чеком", "Share receipt", "Поділитися чеком");
        add("Предпросмотр", "Preview", "Попередній перегляд");
        add("Чек", "Receipt", "Чек");
        add("Квадрат", "Square", "Квадрат");
        add("Сторис", "Story", "Сторіс");
        add("Предсказание", "Forecast", "Передбачення");
        add("Позиция", "Item", "Позиція");
        add("Выбрать строку", "Choose a line", "Вибрати рядок");
        add("Пробить еще чек", "Print another receipt", "Пробити ще чек");
        add("печатаю чек дня", "printing daily receipt", "друкую чек дня");
        add("касса выдала еще один чек", "the register issued another receipt", "каса видала ще один чек");
        add("ЧЕК СОХРАНЕН В АРХИВЕ", "RECEIPT SAVED IN ARCHIVE", "ЧЕК ЗБЕРЕЖЕНО В АРХІВІ");
        add("Чек оторван и сохранен в архиве", "Receipt detached and saved in the archive", "Чек відірвано та збережено в архіві");
        add("ДЕНЬ", "DAILY", "ДЕНЬ");
        add("БОНУС", "BONUS", "БОНУС");
        add("ИТОГО:", "TOTAL:", "РАЗОМ:");
        add("ОПЛАТА: принято без понимания", "PAYMENT: accepted without understanding", "ОПЛАТА: прийнято без розуміння");
        add("ПРЕДСКАЗАНИЕ:", "FORECAST:", "ПЕРЕДБАЧЕННЯ:");
        add("Спасибо, что выбрали случайность.", "Thank you for choosing chance.", "Дякуємо, що обрали випадковість.");
        add("Терминал отказанных операций", "Declined Transactions Terminal", "Термінал відхилених операцій");
        add("ОТКЛОНЕНО", "DECLINED", "ВІДХИЛЕНО");
        add("ОПЛАТА ОТКЛОНЕНА", "PAYMENT DECLINED", "ОПЛАТУ ВІДХИЛЕНО");
        add("ПРИЧИНА:", "REASON:", "ПРИЧИНА:");
        add("ИТОГО: действие не требуется", "TOTAL: no action required", "РАЗОМ: дій не потрібно");
        add("Спасибо, что не оплатили лишнее.", "Thank you for not paying for the unnecessary.", "Дякуємо, що не оплатили зайвого.");
        add("Отдел возврата судьбы", "Fate Returns Department", "Відділ повернення долі");
        add("ВОЗВРАТ СУДЬБЫ", "FATE REFUND", "ПОВЕРНЕННЯ ДОЛІ");
        add("ИТОГО: тревога возвращена поставщику", "TOTAL: anxiety returned to supplier", "РАЗОМ: тривогу повернено постачальнику");
        add("ОПЛАТА: аннулировано без объяснений", "PAYMENT: voided without explanation", "ОПЛАТА: анульовано без пояснень");
        add("Спасибо, что сохранили чек.", "Thank you for keeping the receipt.", "Дякуємо, що зберегли чек.");
        add("Касса из будущего", "Checkout from the Future", "Каса з майбутнього");
        add("БУДУЩЕЕ", "FUTURE", "МАЙБУТНЄ");
        add("ЧЕК ИЗ БУДУЩЕГО", "RECEIPT FROM THE FUTURE", "ЧЕК ІЗ МАЙБУТНЬОГО");
        add("ПОМЕТКА: документ прибыл раньше владельца", "NOTE: the document arrived before its owner", "ПОЗНАЧКА: документ прибув раніше за власника");
        add("ИТОГО: будет понятнее позже", "TOTAL: it will make sense later", "РАЗОМ: згодом стане зрозуміліше");
        add("Спасибо, что дождались заранее.", "Thank you for waiting in advance.", "Дякуємо, що дочекалися заздалегідь.");
        add("Служебный отдел Вселенной", "Universe Service Department", "Службовий відділ Всесвіту");
        add("АКТ", "REPORT", "АКТ");
        add("СЛУЖЕБНЫЙ ДОКУМЕНТ", "SERVICE DOCUMENT", "СЛУЖБОВИЙ ДОКУМЕНТ");
        add("ОСНОВАНИЕ:", "BASIS:", "ПІДСТАВА:");
        add("ИТОГО: акт принят к сведению", "TOTAL: report acknowledged", "РАЗОМ: акт узято до відома");
        add("Подпись: Дежурная вероятность.", "Signed: Probability on Duty.", "Підпис: Чергова ймовірність.");
        add("Архив закрытых чеков", "Classified Receipt Archive", "Архів закритих чеків");
        add("НЕ ДЛЯ ВАС", "NOT FOR YOU", "НЕ ДЛЯ ВАС");
        add("ДОКУМЕНТ НЕ ДЛЯ ВАС", "DOCUMENT NOT FOR YOU", "ДОКУМЕНТ НЕ ДЛЯ ВАС");
        add("ДОСТУП: частичный", "ACCESS: partial", "ДОСТУП: частковий");
        add("ИТОГО: достаточно знать главное", "TOTAL: knowing the essentials is enough", "РАЗОМ: достатньо знати головне");
        add("Спасибо, что не вскрыли лишнее.", "Thank you for leaving the rest sealed.", "Дякуємо, що не розкрили зайвого.");
        add("ООО \"Случайность и Партнеры\"", "CHANCE & PARTNERS LLC", "ТОВ \"Випадковість і Партнери\"");
        add("Кассир:", "Cashier:", "Касир:");
        add("ЧЕК N", "RECEIPT No.", "ЧЕК №");
        add("Дата:", "Date:", "Дата:");
        add("Скидка:", "Discount:", "Знижка:");
        add("Не удалось прочитать или сохранить архив. Данные не сброшены.", "Could not read or save the archive. Your data has not been reset.", "Не вдалося прочитати або зберегти архів. Дані не скинуто.");
        add("Спасибо", "Thank you", "Дякуємо");
        add("Оплата отклонена", "Payment declined", "Оплату відхилено");
        add("Возврат судьбы", "Fate refund", "Повернення долі");
        add("Чек из будущего", "Receipt from the future", "Чек із майбутнього");
        add("Служебный документ", "Service document", "Службовий документ");
        add("Документ не для вас", "Document not for you", "Документ не для вас");
        add("Неизвестная аномалия", "Unknown anomaly", "Невідома аномалія");
        add("Закрыть", "Close", "Закрити");
        add("Архив поврежден", "Archive is damaged", "Архів пошкоджено");
        add("СЛУЖЕБНЫЙ РЕЖИМ / КАССА 01", "SERVICE MODE / REGISTER 01", "СЛУЖБОВИЙ РЕЖИМ / КАСА 01");
        add("НАСТРОЙКИ ТЕРМИНАЛА", "TERMINAL SETTINGS", "НАЛАШТУВАННЯ ТЕРМІНАЛА");
        add("ЯЗЫК", "LANGUAGE", "МОВА");
        add("Системный", "System", "Системна");
        add("Язык новых чеков и интерфейса. Сохраненные чеки не изменятся.", "Language of new receipts and the interface. Saved receipts will not change.", "Мова нових чеків та інтерфейсу. Збережені чеки не зміняться.");
        add("Тема чека", "Receipt theme", "Тема чека");
        add("Тема:", "Theme:", "Тема:");
        add("Авто", "Auto", "Авто");
        add("Тема дня", "Theme of the day", "Тема дня");
        add("Игры", "Gaming", "Ігри");
        add("Офис", "Office", "Офіс");
        add("Школа", "School", "Школа");
        add("Студенчество", "Student life", "Студентство");
        add("Режим поддержки", "Support mode", "Режим підтримки");
        add("Только для новых чеков. В режиме поддержки — добрые товары и предсказания без редких чеков и рекомендаций.",
                "New receipts only. Support mode uses positive items and forecasts, without rare receipts or recommendations.",
                "Лише для нових чеків. У режимі підтримки — добрі товари й передбачення без рідкісних чеків і рекомендацій.");
        add("Касса добрых мелочей", "Little Kindnesses", "Каса добрих дрібниць");
        add("Друг на смене", "A friend on duty", "Друг на зміні");
        add("один шаг за раз", "one step at a time", "один крок за раз");
        add("ОПЛАТА: не требуется", "PAYMENT: not required", "ОПЛАТА: не потрібна");
        add("Можно идти в своём темпе.", "Go at your own pace.", "Можна йти у своєму темпі.");
        add("Минута для себя", "A moment for yourself", "Хвилина для себе");
        add("Тёплый разговор", "A warm conversation", "Тепла розмова");
        add("Лишняя минутка отдыха", "An extra minute of rest", "Зайва хвилина відпочинку");
        add("Доброе слово", "A kind word", "Добре слово");
        add("Небольшой шаг сегодня тоже считается.", "Even a small step counts today.", "Сьогодні навіть маленький крок має значення.");
        add("Пауза — тоже часть пути.", "Taking a break is part of the journey.", "Пауза — теж частина шляху.");
        add("ВИБРАЦИЯ КЛАВИШ", "KEY HAPTICS", "ВІБРАЦІЯ КЛАВІШ");
        add("ЗВУК ПРИНТЕРА", "PRINTER SOUND", "ЗВУК ПРИНТЕРА");
        add("Проверить уведомления", "Test notifications", "Перевірити сповіщення");
        add("Тест отправлен. Проверьте уведомления.", "Test sent. Check your notifications.", "Тест надіслано. Перевір сповіщення.");
        add("Не удалось отправить. Проверьте настройки Android.", "Couldn’t send a test. Check Android settings.", "Не вдалося надіслати тест. Перевір налаштування Android.");
        add("Местное время. В режиме энергосбережения Android может задержать уведомление.", "Local time. Battery Saver may delay delivery.", "Місцевий час. У режимі енергозбереження Android може затримати сповіщення.");
        add("При включении прозвучит образец. Проверь громкость медиа и отключи беззвучный режим.", "Turn on for a sample. Check media volume, silent mode and Do Not Disturb.", "Під час увімкнення почуєш зразок. Перевір гучність медіа, тихий режим і «Не турбувати».");
        add("Android отключил анимации. Проверь настройки анимации и энергосбережения.", "Android has disabled animations. Check animation and battery settings.", "Android вимкнув анімації. Перевір налаштування анімації та енергозбереження.");
        add("Чек печатается по строкам.", "Receipts print line by line.", "Чек друкується по рядках.");
        add("Чек появится сразу, без анимации.", "Receipts appear instantly, without animation.", "Чек з’явиться одразу, без анімації.");
        add("Спрашивай сколько угодно. Один раз в день печатается только чек дня.", "Ask as often as you like. Only the daily receipt is limited to one per day.", "Питай скільки завгодно. Лише чек дня друкується раз на день.");
        add("Выбери товар, чтобы вычеркнуть его из чека. Вернуть его не получится.", "Tap an item to cross it off the receipt. This can’t be undone.", "Натисни на товар, щоб викреслити його з чека. Повернути його не вийде.");
        add("Отменить товар", "Cancel item", "Скасувати товар");
        add("Открыть коллекцию и выбрать значок", "Open collection and choose a badge", "Відкрити колекцію та вибрати значок");
        add("ДОПТОВАРЫ В ЧЕКЕ", "RECEIPT RECOMMENDATIONS", "ДОДАТКОВІ ТОВАРИ В ЧЕКУ");
        add("СКОРОСТЬ ПЕЧАТИ", "PRINT SPEED", "ШВИДКІСТЬ ДРУКУ");
        add("МЕДЛЕННО", "SLOW", "ПОВІЛЬНО");
        add("ОБЫЧНО", "NORMAL", "ЗВИЧАЙНО");
        add("СРАЗУ", "INSTANT", "ОДРАЗУ");
        add("СЕРВИСНЫЕ ОПЕРАЦИИ", "SERVICE OPERATIONS", "СЕРВІСНІ ОПЕРАЦІЇ");
        add("СБРОСИТЬ ПРЕДПОЧТЕНИЯ", "RESET PREFERENCES", "СКИНУТИ ВПОДОБАННЯ");
        add("СБРОС ПРЕДПОЧТЕНИЙ", "RESET PREFERENCES", "СКИДАННЯ ВПОДОБАНЬ");
        add("Забыть выбранные и отмененные товары, любимые темы и недавние фразы? Архив останется на месте.", "Forget selected and canceled items, favorite themes and recent phrases? The archive will stay intact.", "Забути обрані та скасовані товари, улюблені теми й недавні фрази? Архів залишиться на місці.");
        add("СБРОСИТЬ", "RESET", "СКИНУТИ");
        add("ОЧИСТИТЬ АРХИВ И КОЛЛЕКЦИЮ", "CLEAR ARCHIVE AND COLLECTION", "ОЧИСТИТИ АРХІВ І КОЛЕКЦІЮ");
        add("ОЧИСТКА КАССЫ", "CLEAR REGISTER", "ОЧИЩЕННЯ КАСИ");
        add("Удалить все чеки, избранное, отметки о предсказаниях, коллекцию аномалий и значки? Это действие нельзя отменить.",
                "Delete all receipts, favorites, forecast marks, the anomaly collection and badges? This cannot be undone.",
                "Видалити всі чеки, обране, відмітки про передбачення, колекцію аномалій і значки? Цю дію неможливо скасувати.");
        add("ОЧИСТИТЬ", "CLEAR", "ОЧИСТИТИ");
        add("ДАННЫЕ ХРАНЯТСЯ ТОЛЬКО НА ЭТОМ УСТРОЙСТВЕ", "DATA STAYS ON THIS DEVICE ONLY", "ДАНІ ЗБЕРІГАЮТЬСЯ ЛИШЕ НА ЦЬОМУ ПРИСТРОЇ");
        add("ГОТОВО", "DONE", "ГОТОВО");
        add("ТРЕБУЕТСЯ ПОДТВЕРЖДЕНИЕ", "CONFIRMATION REQUIRED", "ПОТРІБНЕ ПІДТВЕРДЖЕННЯ");
        add("ОТМЕНА", "CANCEL", "СКАСУВАТИ");
        add("Предпочтения кассы сброшены", "Register preferences reset", "Уподобання каси скинуто");
        add("Архив и коллекция очищены", "Archive and collection cleared", "Архів і колекцію очищено");
        add("Сначала пробей чек", "Print a receipt first", "Спочатку пробий чек");
        add("Охране нечего отменять", "Nothing for security to cancel", "Охороні нічого скасовувати");
        add("СЛУЖЕБНАЯ ОПЕРАЦИЯ", "SERVICE OPERATION", "СЛУЖБОВА ОПЕРАЦІЯ");
        add("Выберите позицию, пока старший кассир не смотрит.", "Choose an item while the head cashier is not looking.", "Оберіть позицію, поки старший касир не дивиться.");
        add("КАССИР ПЕРЕДУМАЛ", "CASHIER CHANGED THEIR MIND", "КАСИР ПЕРЕДУМАВ");
        add("ОХРАНА, ОТМЕНА:", "SECURITY, CANCEL:", "ОХОРОНО, СКАСУВАННЯ:");
        add("Касса добавила:", "Register added:", "Каса додала:");
        add("Поиск: текст, магазин, дата", "Search: text, shop, date", "Пошук: текст, магазин, дата");
        add("Поиск по архиву чеков", "Search receipt archive", "Пошук в архіві чеків");
        add("Избранное", "Favorites", "Обране");
        add("Редкие", "Rare", "Рідкісні");
        add("Найдено:", "Found:", "Знайдено:");
        add("· Всего:", "· Total:", "· Усього:");
        add("Архив пока пуст. Пробейте первый чек.", "The archive is empty. Print your first receipt.", "Архів поки порожній. Пробийте перший чек.");
        add("Чеки не найдены. Измените поиск или фильтры.", "No receipts found. Change your search or filters.", "Чеків не знайдено. Змініть пошук або фільтри.");
        add("Показать ещё", "Show more", "Показати ще");
        add("Коллекция аномалий", "Anomaly collection", "Колекція аномалій");
        add("Каждый новый тип редкого чека открывает значок. Выберите один для своего терминала.", "Each new type of rare receipt unlocks a badge. Choose one for your terminal.", "Кожен новий тип рідкісного чека відкриває значок. Виберіть один для свого термінала.");
        add("Коллекция собрана! Выберите значок для своего терминала.", "Collection complete! Choose a badge for your terminal.", "Колекцію зібрано! Виберіть значок для свого термінала.");
        add("Пока не найдено", "Not discovered yet", "Ще не знайдено");
        add("Выбрать значок", "Use badge", "Вибрати значок");
        add("На терминале", "On terminal", "На терміналі");
        add("Снять значок", "Remove badge", "Зняти значок");
        add("Открыть последний чек", "Open latest receipt", "Відкрити останній чек");
        add("Последняя находка:", "Last found:", "Остання знахідка:");
        add("Отменено:", "Canceled:", "Скасовано:");
        add("поз. · изменения сохранены", "items · changes saved", "поз. · зміни збережено");
        add("★ В избранном", "★ Favorite", "★ В обраному");
        add("☆ В избранное", "☆ Add favorite", "☆ До обраного");
        add("Убрать чек из избранного", "Remove receipt from favorites", "Вилучити чек з обраного");
        add("Добавить чек в избранное", "Add receipt to favorites", "Додати чек до обраного");
        add("Открыть", "Open", "Відкрити");
        add("Поделиться", "Share", "Поділитися");
        add("Фискальный Оракул", "Fiscal Oracle", "Фіскальний Оракул");
        add("Чек судьбы", "Receipt of fate", "Чек долі");
        add("ПОМЕТКА:", "NOTE:", "ПОЗНАЧКА:");
        add("ДОСТУП:", "ACCESS:", "ДОСТУП:");
        add("Открой чек дня или пробей дополнительный.", "Open the daily receipt or print an extra one.", "Відкрий чек дня або пробий додатковий.");
        add("Отрыв бумаги не удаляет сохраненный чек.", "Tearing off the paper does not delete the saved receipt.", "Відривання паперу не видаляє збережений чек.");
        add("КАССА ОТКРЫТА", "REGISTER OPEN", "КАСУ ВІДКРИТО");
        add("ЧЕК ДНЯ: не пробит", "DAILY RECEIPT: not printed", "ЧЕК ДНЯ: не пробито");
        add("ИТОГО: ожидает странностей", "TOTAL: awaiting oddities", "РАЗОМ: очікує на дивацтва");
        add("нажми кнопку, и бумага сама все расскажет", "press the button and let the paper tell the story", "натисни кнопку, і папір сам усе розповість");
        add("Открыть чек дня", "Open daily receipt", "Відкрити чек дня");
        add("ЧЕК", "RECEIPT", "ЧЕК");
        add("Архивный чек", "Archived receipt", "Архівний чек");
        add("СКРЫТО", "HIDDEN", "ПРИХОВАНО");
        add("РЕДКИЙ", "RARE", "РІДКІСНИЙ");
        add("Предсказание спряталось в складках чека.", "The forecast is hiding in the folds of the receipt.", "Передбачення сховалося в складках чека.");
        add("С ЭТИМ ЧЕКОМ ТАКЖЕ БЕРУТ", "ALSO PICKED WITH THIS RECEIPT", "ІЗ ЦИМ ЧЕКОМ ТАКОЖ БЕРУТЬ");
        add("касса сегодня почти не настаивает", "the register is barely insisting today", "каса сьогодні майже не наполягає");
        add("рекомендации кассы · осталось подозрительно мало", "register recommendations · suspiciously low stock", "рекомендації каси · залишилося підозріло мало");
        add("ВАМ", "FOR YOU", "ВАМ");
        add("В ЧЕКЕ", "ADDED", "У ЧЕКУ");
        add("+ ВЗЯТЬ", "+ TAKE", "+ ВЗЯТИ");
        add("0.00 · добавлено", "0.00 · added", "0.00 · додано");
        add("0.00 · мало", "0.00 · few left", "0.00 · мало");
        add("[ОТМЕНЕНО]", "[CANCELED]", "[СКАСОВАНО]");
        // Localized offline fallbacks are used if a bundled content file cannot be read.
        add("Не вся информация тебе нужна. Часть дня справится без отчета.", "You do not need every detail. Part of the day can manage without a report.", "Не вся інформація тобі потрібна. Частина дня впорається без звіту.");
        add("Главное скрыто не потому, что опасно, а потому что еще не созрело.", "The important part is hidden because it is not ready, not because it is dangerous.", "Головне приховано не тому, що небезпечне, а тому, що ще не дозріло.");
        add("Если знак закрыт черной полосой, возможно, он просто отдыхает.", "If a sign is covered by a black bar, perhaps it is simply resting.", "Якщо знак закрито чорною смугою, можливо, він просто відпочиває.");
        add("Сегодня достаточно знать следующий шаг. Остальное пусть нервничает без тебя.", "Today you only need to know the next step. Let the rest worry without you.", "Сьогодні досить знати наступний крок. Решта нехай нервує без тебе.");
        add("Часть правды будет выдана позже, когда перестанет выглядеть драматично.", "Part of the truth will be released later, once it stops looking dramatic.", "Частину правди видадуть пізніше, коли вона перестане здаватися драматичною.");
        add("Не расшифровывай всё подряд. Некоторые странности работают лучше молча.", "Do not decode everything. Some oddities work better in silence.", "Не розшифровуй усе підряд. Деякі дивацтва краще працюють мовчки.");
        add("Операция отклонена, потому что лишняя тревога не прошла проверку.", "The transaction was declined because unnecessary anxiety failed verification.", "Операцію відхилено, бо зайва тривога не пройшла перевірку.");
        add("Касса отказалась списывать с тебя еще один повод переживать.", "The register refused to charge you for another reason to worry.", "Каса відмовилася списувати з тебе ще один привід хвилюватися.");
        add("Сегодня можно не оплачивать чужую срочность.", "Today you do not have to pay for someone else's urgency.", "Сьогодні можна не оплачувати чужу терміновість.");
        add("Сегодня можно вернуть одну лишнюю претензию к себе. Упаковка не требуется.", "Today you may return one unnecessary complaint about yourself. No packaging required.", "Сьогодні можна повернути одну зайву претензію до себе. Пакування не потрібне.");
        add("Тревога возвращена поставщику, потому что не подошла по размеру.", "Anxiety has been returned to the supplier because it did not fit.", "Тривогу повернено постачальнику, бо вона не підійшла за розміром.");
        add("Старый страх принят обратно без объяснительной.", "An old fear has been accepted for return without a written explanation.", "Старий страх прийнято назад без пояснювальної записки.");
        add("Не всё важное выглядит как событие. Некоторые победы проходят по внутренним документам.", "Not everything important looks like an event. Some victories stay in the internal records.", "Не все важливе схоже на подію. Деякі перемоги проходять за внутрішніми документами.");
        add("Комиссия признала день странным, но пригодным для дальнейшего использования.", "The committee found the day unusual but fit for continued use.", "Комісія визнала день дивним, але придатним для подальшого використання.");
        add("Внутренний отдел качества одобрил маленький прогресс.", "The internal quality department has approved a little progress.", "Внутрішній відділ якості схвалив невеликий поступ.");
        add("Аптека тревожных мыслей", "Pharmacy of Anxious Thoughts", "Аптека тривожних думок");
        add("Ларек надежды", "Hope Corner Store", "Крамничка надії");
        add("Супермаркет странных решений", "Strange Decisions Supermarket", "Супермаркет дивних рішень");
        add("АЗС жизненной энергии", "Life Energy Gas Station", "Заправка життєвих сил");
        add("Кофейня прокрастинации", "Procrastination Cafe", "Кав'ярня прокрастинації");
        add("Строймаркет самооценки", "Self-Esteem Hardware", "Госптовари для самооцінки");
        add("Ночной киоск случайностей", "Midnight Coincidence Kiosk", "Кіоск нічних збігів");
        add("Канцелярия неизбежного", "Office of Inevitability", "Бюро неминучості");
        add("Отдел мелких побед", "Tiny Victories Department", "Відділ маленьких перемог");
        add("Буфет почти нормального дня", "Almost Normal Day Buffet", "Буфет майже нормального дня");
        add("Вселенная", "The Universe", "Всесвіт");
        add("Смена N 404", "Shift No. 404", "Зміна №404");
        add("Случайный отдел", "Department of Chance", "Відділ випадковостей");
        add("Терминал B", "Terminal B", "Термінал B");
        add("Оператор настроения", "Mood Operator", "Оператор настрою");
        add("Дежурная вероятность", "Probability on Duty", "Чергова ймовірність");
        add("Неловкий разговор", "Awkward conversation", "Незручна розмова");
        add("Маленькая победа", "Small victory", "Маленька перемога");
        add("Сомнительное решение", "Questionable decision", "Сумнівне рішення");
        add("Кофе как жизненная опора", "Coffee as life support", "Кава як життєва опора");
        add("Пять минут уверенности", "Five minutes of confidence", "П'ять хвилин упевненості");
        add("Пакет для планов", "Bag for plans", "Пакет для планів");
        add("Тревога без сахара", "Sugar-free anxiety", "Тривога без цукру");
        add("Скидка на драму", "Discount drama", "Драма зі знижкою");
        add("Запасной аргумент", "Backup argument", "Запасний аргумент");
        add("Невидимый дедлайн", "Invisible deadline", "Невидимий дедлайн");
        add("Случайная удача", "Accidental luck", "Випадкове везіння");
        add("Пауза между мыслями", "Pause between thoughts", "Пауза між думками");
        add("Бонус за терпение", "Patience bonus", "Бонус за терпіння");
        add("Недосказанность", "Something left unsaid", "Щось недомовлене");
        add("Шанс все переиграть", "Chance to start over", "Шанс усе переграти");
        add("Возврат к себе", "Return to yourself", "Повернення до себе");
        add("Лишняя вкладка в голове", "Extra mental tab", "Зайва вкладка в голові");
        add("Мотивация, 1 шт", "Motivation, 1 unit", "Мотивація, 1 шт");
        add("Теплый знак", "A warm sign", "Теплий знак");
        add("Почти план", "Almost a plan", "Майже план");
        add("терпимо", "acceptable", "прийнятно");
        add("сомнительно", "questionable", "сумнівно");
        add("почти нормально", "almost normal", "майже нормально");
        add("можно жить", "livable", "можна жити");
        add("без сдачи", "no change due", "без решти");
        add("на удивление ровно", "surprisingly steady", "напрочуд рівно");
        add("чуть лучше, чем казалось", "a little better than it seemed", "трохи краще, ніж здавалося");
        add("требует кофе", "requires coffee", "потребує кави");
        add("Сегодня не спорь с техникой. Она в настроении.", "Do not argue with technology today. It is in a mood.", "Сьогодні не сперечайся з технікою. Вона не в гуморі.");
        add("Если день начался странно, возможно, он просто прогревается.", "If the day started strangely, it may simply be warming up.", "Якщо день почався дивно, можливо, він просто розігрівається.");
        add("Не принимай важные решения на голодный процессор.", "Do not make important decisions on an unfed processor.", "Не ухвалюй важливих рішень на голодний процесор.");
        add("Сдача будет выдана вниманием. Мелкими.", "Your change will be paid in attention. In small denominations.", "Решту видадуть увагою. Дрібними.");
        add("Вероятность маленькой победы повышена после второго кофе.", "The chance of a small victory increases after the second coffee.", "Імовірність маленької перемоги зростає після другої кави.");
        add("Один человек сегодня скажет глупость. Это может быть кто угодно. Даже не ты.", "Someone will say something silly today. It could be anyone. Even someone else.", "Хтось сьогодні скаже дурницю. Це може бути будь-хто. Навіть не ти.");
        add("Не ищи знак. Ты уже держишь чек.", "Do not look for a sign. You are already holding the receipt.", "Не шукай знак. Ти вже тримаєш чек.");
        add("Удача рядом, но она пока выбирает пакет.", "Luck is nearby, but it is still choosing a shopping bag.", "Удача поруч, але вона ще обирає пакет.");
        add("Сегодня можно отложить тревогу. Гарантия действует до вечера.", "Today you can postpone anxiety. The warranty lasts until evening.", "Сьогодні можна відкласти тривогу. Гарантія діє до вечора.");
        add("Ваше будущее оплачено бонусами. Частично.", "Your future has been paid for with reward points. Partly.", "Ваше майбутнє оплачено бонусами. Частково.");
        add("Если план развалится, назови это тестовой версией.", "If the plan falls apart, call it a test version.", "Якщо план розвалиться, назви це тестовою версією.");
        add("Важная мысль придет не вовремя, но зато эффектно.", "An important thought will arrive at the wrong time, but make a great entrance.", "Важлива думка прийде невчасно, зате ефектно.");
        add("Сегодня лучше не доверять вещам, которые сами открываются в браузере.", "Today it is best not to trust things that open themselves in the browser.", "Сьогодні краще не довіряти речам, які самі відкриваються в браузері.");
        add("Твоя продуктивность ушла на обед. Она обещала вернуться.", "Your productivity has gone to lunch. It promised to come back.", "Твоя продуктивність пішла на обід. Вона обіцяла повернутися.");
        add("Кто-то оценит твою выдержку. Возможно, это будешь ты.", "Someone will appreciate your composure. It might be you.", "Хтось оцінить твою витримку. Можливо, це будеш ти.");
        add("Не торопи события. Они и так без расписания.", "Do not rush events. They have no schedule anyway.", "Не квап події. Вони й так без розкладу.");
        add("Один маленький шаг сегодня будет выглядеть подозрительно взрослым.", "One small step today will look suspiciously grown-up.", "Один маленький крок сьогодні виглядатиме підозріло дорослим.");
        add("Все будет не идеально, зато с характером.", "Nothing will be perfect, but at least it will have character.", "Усе буде неідеальним, зате з характером.");
        add("День выдаст сдачу странным способом.", "The day will give you change in a strange way.", "День видасть решту дивним способом.");
        add("Не выбрасывай случайную идею. Она еще может притвориться планом.", "Do not discard a random idea. It may yet pass itself off as a plan.", "Не викидай випадкову ідею. Вона ще може прикинутися планом.");
        add("Сегодня тебе положена скидка на самокритику.", "Today you are entitled to a discount on self-criticism.", "Сьогодні тобі належить знижка на самокритику.");
        add("Если что-то не получается, сделай вид, что это интерактив.", "If something is not working, pretend it is an interactive feature.", "Якщо щось не виходить, удавай, що це інтерактив.");
        add("Хорошая новость придет в обычной упаковке.", "Good news will arrive in ordinary packaging.", "Добра новина прийде у звичайному пакуванні.");
        add("Сегодня можно быть человеком, а не проектом.", "Today you are allowed to be a person instead of a project.", "Сьогодні можна бути людиною, а не проєктом.");
        add("Твое терпение почти накопило кэшбэк.", "Your patience has almost earned its cashback.", "Твоє терпіння майже накопичило кешбек.");
        add("РЕДКИЙ ЧЕК: касса моргнула первой.", "RARE RECEIPT: the register blinked first.", "РІДКІСНИЙ ЧЕК: каса кліпнула першою.");
        add("Дубликат тревоги аннулирован вручную.", "Duplicate anxiety canceled manually.", "Дублікат тривоги скасовано вручну.");
        add("Возврат судьбы одобрен без очереди.", "Fate refund approved without waiting in line.", "Повернення долі схвалено без черги.");
        add("Этот чек не должен был напечататься, но ему стало интересно.", "This receipt was not supposed to print, but it got curious.", "Цей чек не мав друкуватися, але йому стало цікаво.");
        add("Предчек из будущего просит не паниковать заранее.", "A preliminary receipt from the future requests no advance panic.", "Попередній чек із майбутнього просить не панікувати наперед.");
    }
}
