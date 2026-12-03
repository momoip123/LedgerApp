package com.ledger.app.ui.i18n

import androidx.compose.runtime.*
import androidx.compose.runtime.mutableStateOf
import android.content.Context

enum class AppLanguage(val code: String, val native: String) {
    ZH("zh-CN", "简体中文"),
    ZH_TW("zh-TW", "繁體中文"),
    EN("en-US", "English"),
    EN_GB("en-GB", "English"),
    FR("fr-FR", "Français"),
    FR_CA("fr-CA", "Français (Canada)"),
    PT_BR("pt-BR", "Português"),
    PT_PT("pt-PT", "Português (Portugal)"),
    ES("es-ES", "Español"),
    AR("ar", "العربية"),
    RU("ru-RU", "Русский"),
    DE("de-DE", "Deutsch"),
    JA("ja-JP", "日本語"),
    KO("ko-KR", "한국어"),
    KO_KP("ko-KP", "조선어"),
    HI("hi-IN", "हिन्दी"),
    ID("id-ID", "Bahasa Indonesia"),
    TR("tr-TR", "Türkçe"),
    VI("vi-VN", "Tiếng Việt"),
    TH("th-TH", "ไทย"),
    IT("it-IT", "Italiano"),
    BN("bn-BD", "বাংলা"),
    UR("ur-PK", "اردو"),
    FA("fa-IR", "فارسی"),
    UK("uk-UA", "Українська"),
    PL("pl-PL", "Polski"),
    NL("nl-NL", "Nederlands"),
    FIL("fil-PH", "Filipino"),
    MS("ms-MY", "Bahasa Melayu"),
    SV("sv-SE", "Svenska"),
    DA("da-DK", "Dansk"),
    NB("nb-NO", "Norsk Bokmål"),
    FI("fi-FI", "Suomi"),
    EL("el-GR", "Ελληνικά"),
    HE("he-IL", "עברית"),
    RO("ro-RO", "Română"),
    CS("cs-CZ", "Čeština"),
    HU("hu-HU", "Magyar"),
    BG("bg-BG", "Български"),
    SK("sk-SK", "Slovenčina"),
    HR("hr-HR", "Hrvatski"),
    SR_CYRL("sr-Cyrl-RS", "Srpski (Cyrillic)"),
    SR_LATN("sr-Latn-RS", "Srpski (Latin)"),
    TA("ta-IN", "தமிழ்"),
    TE("te-IN", "తెలుగు"),
    MR("mr-IN", "मराठी"),
    KN("kn-IN", "ಕನ್ನಡ"),
    MY("my-MM", "မြန်မာ"),
    SW("sw-KE", "Kiswahili"),
    HA("ha-NG", "Hausa");

    companion object {
        /** 界面上可供选择的语言；其余语言仅保留翻译数据，用于兼容旧版本。 */
        val supported: List<AppLanguage> = listOf(
            ZH, ZH_TW, EN, FR, RU, ES, AR, KO_KP, KO, JA, PT_BR, ID, HI, BN
        )
    }

    val locale: java.util.Locale get() = java.util.Locale.forLanguageTag(code)
    val isRtl: Boolean get() = this == AR || this == UR || this == FA || this == HE
}

/** 内置翻译表的列顺序，与枚举顺序无关，新增语言不受影响 */
private val BASE_ORDER = listOf(
    AppLanguage.EN, AppLanguage.JA, AppLanguage.KO,
    AppLanguage.ES, AppLanguage.FR, AppLanguage.DE, AppLanguage.RU
)

private val TRANS: Map<String, List<String>> = mapOf(
    "共" to listOf("Total", "合計", "합계", "Total", "Total", "Gesamt", "Всего"),
    "日均" to listOf("Avg", "1日平均", "일평균", "Media diaria", "Moyenne/jour", "Täglich ø", "В среднем"),
    "比上期" to listOf("vs last period", "前期比", "이전 대비", "vs anterior", "vs préc.", "ggü. Vorperiode", "к пред. периоду"),
    "收支结余" to listOf("Balance", "収支残高", "수지 잔액", "Saldo", "Solde", "Saldo", "Баланс"),
    "趋势" to listOf("Trend", "推移", "추세", "Tendencia", "Tendance", "Trend", "Динамика"),
    "明细" to listOf("Details", "明細", "상세", "Detalles", "Détails", "Details", "Детали"),
    "全部明细" to listOf("All details", "すべての明細", "전체 상세", "Todos los detalles", "Tous les détails", "Alle Details", "Все детали"),
    "全部记录" to listOf("All records", "全記録", "전체 기록", "Todos los registros", "Toutes les entrées", "Alle Einträge", "Все записи"),
    "本期" to listOf("This period", "今回", "이번 기간", "Este período", "Cette période", "Dieser Zeitraum", "Этот период"),
    "近7天" to listOf("Last 7 days", "直近7日", "최근 7일", "Últimos 7 días", "7 derniers jours", "Letzte 7 Tage", "Последние 7 дней"),
    "自定义时间" to listOf("Custom range", "カスタム期間", "사용자 지정 기간", "Rango personalizado", "Période personnalisée", "Eigener Zeitraum", "Свой период"),
    "快捷选择" to listOf("Quick select", "クイック選択", "빠른 선택", "Selección rápida", "Sélection rapide", "Schnellauswahl", "Быстрый выбор"),
    "全部" to listOf("All", "すべて", "전체", "Todo", "Tout", "Alle", "Все"),
    "近一年" to listOf("Last year", "過去1年", "최근 1년", "Último año", "Dernière année", "Letztes Jahr", "Последний год"),
    "近30天" to listOf("Last 30 days", "過去30日", "최근 30일", "Últimos 30 días", "30 derniers jours", "Letzte 30 Tage", "Последние 30 дней"),
    "自定义头像" to listOf("Custom avatar", "カスタムアバター", "사용자 지정 아바타", "Avatar personalizado", "Avatar personnalisé", "Eigenes Profilbild", "Своё изображение"),
    "选择图片" to listOf("Choose image", "画像を選択", "이미지 선택", "Elegir imagen", "Choisir une image", "Bild auswählen", "Выбрать изображение"),
    "更换图片" to listOf("Change image", "画像を変更", "이미지 변경", "Cambiar imagen", "Changer d’image", "Bild ändern", "Сменить изображение"),
    "头像大小" to listOf("Avatar size", "アバターの大きさ", "아바타 크기", "Tamaño del avatar", "Taille de l’avatar", "Avatar-Größe", "Размер изображения"),
    "点击可重新选择" to listOf("Tap to choose again", "タップして再選択", "다시 선택하려면 탭", "Toca para elegir de nuevo", "Appuyez pour changer", "Tippen zum Ändern", "Нажмите, чтобы выбрать"),
    "默认头像颜色" to listOf("Default avatar color", "既定のアバター色", "기본 아바타 색상", "Color de avatar predeterminado", "Couleur par défaut", "Standard-Avatarfarbe", "Цвет аватара по умолчанию"),
    "PDF 文档" to listOf("PDF document", "PDF 文書", "PDF 문서", "Documento PDF", "Document PDF", "PDF-Dokument", "PDF-документ"),
    "适合打印和分享的 .pdf · 自动分页排版" to listOf("Print-ready .pdf · automatic pagination", "印刷・共有向け .pdf · 自動改ページ", "인쇄·공유용 .pdf · 자동 페이지 나눔", "PDF listo para imprimir · paginación automática", "PDF prêt à imprimer · pagination automatique", "Druckfertiges PDF · automatische Seitenumbrüche", "PDF для печати · автоматическая разбивка"),
    "收起" to listOf("Show less", "閉じる", "접기", "Mostrar menos", "Réduire", "Weniger anzeigen", "Свернуть"),
    "查看更多" to listOf("View more", "もっと見る", "더 보기", "Ver más", "Voir plus", "Mehr anzeigen", "Показать ещё"),
    "合计" to listOf("Total", "合計", "합계", "Total", "Total", "Gesamt", "Итого"),
    "本周" to listOf("This week", "今週", "이번 주", "Esta semana", "Cette semaine", "Diese Woche", "Эта неделя"),
    "下周" to listOf("Next week", "来週", "다음 주", "Próxima semana", "Semaine prochaine", "Nächste Woche", "Следующая неделя"),
    "明天" to listOf("Tomorrow", "明日", "내일", "Mañana", "Demain", "Morgen", "Завтра"),
    "天" to listOf("days", "日", "일", "días", "jours", "Tage", "дней"),
    "笔明细" to listOf("entries", "件の明細", "건 상세", "movimientos", "opérations", "Einträge", "записей"),
    "保存" to listOf("Save", "保存する", "저장", "Guardar", "Enregistrer", "Speichern", "Сохранить"),
    "取消" to listOf("Cancel", "キャンセル", "취소", "Cancelar", "Annuler", "Abbrechen", "Отмена"),
    "删除" to listOf("Delete", "削除", "삭제", "Eliminar", "Supprimer", "Löschen", "Удалить"),
    "关闭" to listOf("Close", "閉じる", "닫기", "Cerrar", "Fermer", "Schließen", "Закрыть"),
    "刷新" to listOf("Refresh", "更新", "새로고침", "Actualizar", "Actualiser", "Aktualisieren", "Обновить"),
    "正在刷新汇率" to listOf("Refreshing rates", "為替レートを更新中", "환율 새로고침 중", "Actualizando tipos", "Actualisation des taux", "Kurse werden aktualisiert", "Обновление курсов"),
    "已保存接口，正在拉取最新汇率…" to listOf("API saved, fetching the latest rates…", "APIを保存しました。最新レートを取得中…", "API를 저장했습니다. 최신 환율을 가져오는 중…", "API guardada; obteniendo tipos…", "API enregistrée ; récupération des taux…", "API gespeichert; Kurse werden geladen…", "API сохранён; загружаем курсы…"),
    "汇率已更新，共 %d 种货币" to listOf("Rates updated: %d currencies", "レートを更新しました（%d 通貨）", "환율 업데이트 완료 · %d개 통화", "Tipos actualizados: %d monedas", "Taux mis à jour : %d devises", "Kurse aktualisiert: %d Währungen", "Курсы обновлены: %d валют"),
    "汇率刷新失败：%s" to listOf("Rate refresh failed: %s", "レート更新に失敗：%s", "환율 새로고침 실패: %s", "Error al actualizar: %s", "Échec de l'actualisation : %s", "Aktualisierung fehlgeschlagen: %s", "Ошибка обновления курсов: %s"),
    "未知错误" to listOf("Unknown error", "不明なエラー", "알 수 없는 오류", "Error desconocido", "Erreur inconnue", "Unbekannter Fehler", "Неизвестная ошибка"),
    "刷新中" to listOf("Refreshing", "更新中", "새로고침 중", "Actualizando", "Actualisation", "Aktualisiere", "Обновление"),
    "返回" to listOf("Back", "戻る", "뒤로", "Atrás", "Retour", "Zurück", "Назад"),
    "记一笔" to listOf("Add entry", "記録する", "기록하기", "Añadir", "Ajouter", "Hinzufügen", "Добавить"),
    "记" to listOf("L", "記", "기", "A", "L", "L", "З"),
    "编辑账目" to listOf("Edit entry", "記録を編集", "기록 수정", "Editar", "Modifier", "Bearbeiten", "Изменить"),
    "首页" to listOf("Home", "ホーム", "홈", "Inicio", "Accueil", "Start", "Главная"),
    "统计" to listOf("Stats", "統計", "통계", "Estadísticas", "Statistiques", "Statistik", "Статистика"),
    "货币" to listOf("Currency", "通貨", "통화", "Moneda", "Devises", "Währungen", "Валюты"),
    "汇率" to listOf("Exchange rates", "為替レート", "환율", "Tipo de cambio", "Taux de change", "Wechselkurse", "Курсы валют"),
    "我的" to listOf("Profile", "マイページ", "내 정보", "Mi cuenta", "Mon compte", "Profil", "Профиль"),
    "搜索交易 / 分类" to listOf("Search entries / category", "取引・カテゴリを検索", "거래/카테고리 검색", "Buscar movimientos", "Rechercher", "Einträge suchen", "Поиск записей"),
    "最近交易" to listOf("Recent entries", "最近の取引", "최근 거래", "Movimientos recientes", "Transactions récentes", "Letzte Einträge", "Последние операции"),
    "点卡片编辑 · 左滑删除" to listOf("Tap to edit · Swipe left to delete", "タップで編集 · 左スワイプで削除", "탭하여 수정 · 왼쪽으로 밀어 삭제", "Toca para editar · Desliza para borrar", "Touchez pour modifier · Glissez pour supprimer", "Tippen zum Bearbeiten · Links wischen zum Löschen", "Нажмите для правки · Смахните влево для удаления"),
    "还没有账目，点「记一笔」记录第一笔。" to listOf("No entries yet. Tap “Add entry” to record your first one.", "まだ記録がありません。「記録する」から最初の1件を追加しましょう。", "아직 기록이 없습니다. 「기록하기」로 첫 기록을 남겨보세요.", "Aún no hay movimientos. Toca «Añadir» para crear el primero.", "Aucune transaction. Touchez « Ajouter » pour commencer.", "Noch keine Einträge. Tippen Sie auf „Hinzufügen“.", "Записей нет. Нажмите «Добавить», чтобы создать первую."),
    "没有匹配「" to listOf("No matches for “", "一致する「", "「", "No hay resultados para «", "Aucun résultat pour «", "Keine Treffer für „", "Нет совпадений для «"),
    "」的账目。" to listOf("” entries.", "」の記録はありません。", "」 기록이 없습니다.", "» movimientos.", " » transactions.", "“ Einträge.", "» записей."),
    "我的记账本" to listOf("My ledger", "マイ帳簿", "내 가계부", "Mi libro", "Mon carnet", "Mein Haushaltsbuch", "Мой журнал"),
    "本月账本" to listOf("This month's ledger", "今月の帳簿", "이번 달 가계부", "Libro de este mes", "Carnet du mois", "Dieses Monatsbuch", "Журнал месяца"),
    "数据保存在本地" to listOf("Data saved on device", "データは端末に保存", "데이터는 기기에 저장", "Datos guardados en el dispositivo", "Données enregistrées sur l'appareil", "Daten lokal gespeichert", "Данные хранятся на устройстве"),
    "笔 · 统一风格" to listOf("entries · consistent style", "件 · スタイル統一", "건 · 통일된 스타일", "movimientos · estilo uniforme", "opérations · style uniforme", "Einträge · einheitlicher Stil", "записей · единый стиль"),
    "统一风格" to listOf("consistent style", "スタイル統一", "통일된 스타일", "estilo uniforme", "style uniforme", "einheitlicher Stil", "единый стиль"),
    "自定义货币管理" to listOf("Custom currencies", "カスタム通貨管理", "사용자 통화 관리", "Monedas personalizadas", "Devises personnalisées", "Eigene Währungen", "Свои валюты"),
    "导出账单" to listOf("Export statement", "明細を書き出す", "명세서 내보내기", "Exportar movimientos", "Exporter le relevé", "Kontoauszug exportieren", "Экспорт выписки"),
    "导入账单" to listOf("Import statement", "明細を読み込む", "명세서 가져오기", "Importar movimientos", "Importer le relevé", "Kontoauszug importieren", "Импорт выписки"),
    "记账提醒" to listOf("Reminder", "記録リマインダー", "기록 알림", "Recordatorio", "Rappel", "Erinnerung", "Напоминание"),
    "每天 20:00 提醒你记一笔 · 需通知权限" to listOf("Daily 20:00 reminder · notifications required", "毎日20:00に通知 · 通知権限が必要", "매일 20:00 알림 · 알림 권한 필요", "Aviso diario 20:00 · requiere permisos", "Rappel quotidien 20:00 · notifications requises", "Täglich 20:00 Erinnerung · Benachrichtigung nötig", "Напоминание в 20:00 · нужно разрешение"),
    "关闭后不再发送每日提醒" to listOf("No daily reminders after disabling", "オフにすると毎日の通知は届きません", "끄면 매일 알림이 중지됩니다", "Sin avisos diarios al desactivar", "Plus de rappel quotidien une fois désactivé", "Keine tägliche Erinnerung nach dem Ausschalten", "Ежедневные напоминания отключатся"),
    "CSV 表格" to listOf("CSV file", "CSVファイル", "CSV 파일", "Archivo CSV", "Fichier CSV", "CSV-Datei", "CSV-файл"),
    "Excel 工作簿" to listOf("Excel workbook", "Excelブック", "Excel 통합 문서", "Libro de Excel", "Classeur Excel", "Excel-Arbeitsmappe", "Книга Excel"),
    "纯文本 .csv · 体积小，兼容各种表格软件" to listOf("Plain .csv · small, widely compatible", "プレーンな.csv · 軽量で表計算ソフトに対応", "일반 .csv · 가볍고 표 프로그램과 호환", ".csv simple · ligero y compatible", ".csv simple · léger et compatible", "Einfache .csv · klein und kompatibel", ".csv · лёгкий и совместимый"),
    "标准 .xlsx · 双击即可用 Excel / WPS 打开" to listOf("Standard .xlsx · opens in Excel / WPS", "標準.xlsx · Excel / WPSで開けます", "표준 .xlsx · Excel / WPS로 열 수 있음", ".xlsx estándar · abre en Excel / WPS", ".xlsx standard · ouvre dans Excel / WPS", "Standard-.xlsx · öffnet in Excel / WPS", "Стандартный .xlsx · открывается в Excel / WPS"),
    "选择文件格式，随后在系统文件选择器里选保存位置" to listOf("Choose a format, then pick a save location", "形式を選び、保存先を指定してください", "형식을 선택한 뒤 저장 위치를 지정하세요", "Elige un formato y una ubicación", "Choisissez un format puis un emplacement", "Format wählen, dann Speicherort", "Выберите формат и место сохранения"),
    "支持本应用导出的模板，也兼容含「日期 / 金额」表头的表格" to listOf("Supports app templates and tables with Date / Amount headers", "本アプリのテンプレートと「日付 / 金額」見出しの表に対応", "이 앱 템플릿과 「날짜 / 금액」 헤더 표를 지원", "Compatible con plantillas y tablas con cabeceras Fecha / Importe", "Compatible avec nos modèles et tables Date / Montant", "Unterstützt App-Vorlagen und Tabellen mit Datum / Betrag", "Поддерживает шаблоны приложения и таблицы с колонками Дата / Сумма"),
    "月度趋势" to listOf("Monthly trend", "月別トレンド", "월별 추세", "Tendencia mensual", "Tendance mensuelle", "Monatstrend", "Динамика по месяцам"),
    "本月" to listOf("This month", "今月", "이번 달", "Este mes", "Ce mois", "Dieser Monat", "Этот месяц"),
    "总消费" to listOf("Total spent", "総支出", "총지출", "Gasto total", "Total dépensé", "Gesamtausgaben", "Всего расходов"),
    "按本机账目实时统计 · 单位为人民币" to listOf("Live stats from this device · in CNY", "端末の帳簿からリアルタイム集計 · 人民元換算", "이 기기 기록 기준 실시간 통계 · 인민폐 환산", "Estadísticas en vivo · en CNY", "Statistiques en direct · en CNY", "Live-Statistik · in CNY", "Статистика на устройстве · в юанях"),
    "环比" to listOf("MoM", "前月比", "전월 대비", "Var. mensual", "Var. mens.", "ggü. Vormonat", "к пред. мес."),
    "环比 --" to listOf("MoM --", "前月比 --", "전월 대비 --", "Var. mensual --", "Var. mens. --", "ggü. Vormonat --", "к пред. мес. --"),
    "本月还没有支出，记一笔后这里会出现分类占比。" to listOf("No spending this month yet. Category shares appear after your first entry.", "今月はまだ支出がありません。記録するとカテゴリ比率が表示されます。", "이번 달 지출이 없습니다. 기록하면 카테고리 비중이 표시됩니다.", "Sin gastos este mes. Los porcentajes aparecerán al registrar.", "Aucune dépense ce mois. Les catégories apparaîtront après une saisie.", "Noch keine Ausgaben. Kategorien erscheinen nach dem ersten Eintrag.", "Расходов в этом месяце нет. Категории появятся после записи."),
    "换算计算器" to listOf("Converter", "換算計算機", "환율 계산기", "Convertidor", "Convertisseur", "Umrechner", "Конвертер"),
    "实时汇率" to listOf("Live rates", "リアルタイムレート", "실시간 환율", "Tipo en vivo", "Taux en direct", "Live-Kurse", "Онлайн-курсы"),
    "离线汇率" to listOf("Offline rates", "オフラインレート", "오프라인 환율", "Tipo offline", "Taux hors ligne", "Offline-Kurse", "Офлайн-курсы"),
    "更新" to listOf("updated", "更新", "업데이트", "actualizado", "actualisé", "aktualisiert", "обновлено"),
    "添加自定义货币" to listOf("Add custom currency", "カスタム通貨を追加", "사용자 통화 추가", "Añadir moneda", "Ajouter une devise", "Währung hinzufügen", "Добавить валюту"),
    "选择货币" to listOf("Select currency", "通貨を選択", "통화 선택", "Elegir moneda", "Choisir une devise", "Währung wählen", "Выбрать валюту"),
    "全球" to listOf("Global", "世界", "전 세계", "Global", "Mondial", "Global", "Мир"),
    "种货币 · 常用置顶，可搜索" to listOf("currencies · popular first, searchable", "通貨 · よく使う順、検索可", "통화 · 자주 쓰는 순, 검색 가능", "monedas · frecuentes primero", "devises · populaires d'abord", "Währungen · beliebte zuerst", "валют · популярные сверху"),
    "搜索货币代码或名称" to listOf("Search currency code or name", "通貨コードまたは名前を検索", "통화 코드 또는 이름 검색", "Buscar código o nombre", "Rechercher code ou nom", "Währungscode oder Name suchen", "Поиск кода или названия"),
    "没有匹配的货币" to listOf("No matching currency", "一致する通貨がありません", "일치하는 통화가 없습니다", "Sin monedas coincidentes", "Aucune devise trouvée", "Keine passende Währung", "Валюта не найдена"),
    "金额" to listOf("Amount", "金額", "금액", "Importe", "Montant", "Betrag", "Сумма"),
    "分类" to listOf("Category", "カテゴリ", "카테고리", "Categoría", "Catégorie", "Kategorie", "Категория"),
    "选择分类" to listOf("Select category", "カテゴリを選択", "카테고리 선택", "Elegir categoría", "Choisir une catégorie", "Kategorie wählen", "Выбрать категорию"),
    "标题" to listOf("Title", "タイトル", "제목", "Título", "Titre", "Titel", "Название"),
    "备注（可选）" to listOf("Note (optional)", "メモ（任意）", "메모(선택)", "Nota (opcional)", "Note (facultatif)", "Notiz (optional)", "Заметка (необязательно)"),
    "日期" to listOf("Date", "日付", "날짜", "Fecha", "Date", "Datum", "Дата"),
    "币种" to listOf("Currency", "通貨", "통화", "Moneda", "Devise", "Währung", "Валюта"),
    "记账币种" to listOf("Currency", "記録通貨", "기록 통화", "Moneda del registro", "Devise du registre", "Erfassungswährung", "Валюта записи"),
    "折合人民币" to listOf("In CNY", "人民元換算", "인민폐 환산", "En CNY", "En CNY", "In CNY", "В юанях"),
    "双币种记账" to listOf("Dual currency", "二通貨記録", "이중 통화 기록", "Doble moneda", "Double devise", "Doppelte Währung", "Две валюты"),
    "默认单币种 · 点击启用" to listOf("Single currency · tap to enable", "既定は単一通貨 · タップで有効化", "기본 단일 통화 · 눌러서 사용", "Moneda única · toca para activar", "Devise unique · touchez pour activer", "Standard eine Währung · tippen zum Aktivieren", "Одна валюта · нажмите для включения"),
    "外币金额实时换算人民币" to listOf("Convert foreign amounts to CNY live", "外貨を人民元にリアルタイム換算", "외화 금액을 실시간 인민폐로 환산", "Convierte divisas a CNY en vivo", "Conversion en CNY en direct", "Fremdwährung live in CNY", "Пересчёт в юани в реальном времени"),
    "（双币种）" to listOf(" (dual)", "（二通貨）", "(이중 통화)", " (doble)", " (double)", " (doppelt)", " (две валюты)"),
    "收入" to listOf("Income", "収入", "수입", "Ingresos", "Revenus", "Einnahmen", "Доход"),
    "支出" to listOf("Expense", "支出", "지출", "Gastos", "Dépenses", "Ausgaben", "Расход"),
    "手动填写汇率" to listOf("Enter rate manually", "レートを手動入力", "환율 직접 입력", "Introducir tipo manualmente", "Saisir le taux", "Kurs manuell eingeben", "Ввести курс вручную"),
    "搜索结果" to listOf("Search results", "検索結果", "검색 결과", "Resultados", "Résultats", "Suchergebnisse", "Результаты поиска"),
    "搜索全部账目 / 分类" to listOf("Search all entries / categories", "すべての記録・カテゴリを検索", "전체 기록·분류 검색", "Buscar movimientos / categorías", "Rechercher opérations / catégories", "Alle Einträge / Kategorien suchen", "Поиск записей / категорий"),
    "外币记账" to listOf("Foreign currency", "外貨記録", "외화 기록", "Moneda extranjera", "Devise étrangère", "Fremdwährung", "Иностранная валюта"),
    "第二币种金额" to listOf("Second currency amount", "第2通貨の金額", "두 번째 통화 금액", "Importe en segunda moneda", "Montant en 2e devise", "Betrag in zweiter Währung", "Сумма во второй валюте"),
    "自定义货币" to listOf("Custom currencies", "カスタム通貨", "사용자 통화", "Monedas personalizadas", "Devises personnalisées", "Eigene Währungen", "Свои валюты"),
    "添加接口" to listOf("Add an API", "APIを追加", "API 추가", "Añadir API", "Ajouter une API", "API hinzufügen", "Добавить API"),
    "删除这笔账目？" to listOf("Delete this entry?", "この記録を削除しますか？", "이 기록을 삭제할까요?", "¿Eliminar este movimiento?", "Supprimer cette transaction ?", "Diesen Eintrag löschen?", "Удалить эту запись?"),
    "删除后不可恢复。" to listOf("This cannot be undone.", "削除すると元に戻せません。", "삭제하면 되돌릴 수 없습니다.", "No se puede deshacer.", "Action irréversible.", "Dies kann nicht rückgängig gemacht werden.", "Отменить нельзя."),
    "清空全部记账数据" to listOf("Clear all data", "すべての記録データを消去", "모든 기록 데이터 지우기", "Borrar todos los datos", "Effacer toutes les données", "Alle Daten löschen", "Удалить все данные"),
    "将删除全部账单记录，删除后无法恢复。确定要清空吗？" to listOf("All transaction records will be deleted permanently. Clear everything?", "すべての記録を削除します。削除後は元に戻せません。消去しますか？", "모든 거래 기록이 삭제되며 복구할 수 없습니다. 지우시겠습니까?", "Se eliminarán todos los registros de movimientos y no se podrán recuperar. ¿Borrar?", "Toutes les opérations seront supprimées définitivement. Voulez-vous effacer ?", "Alle Buchungseinträge werden dauerhaft gelöscht. Wirklich löschen?", "Все записи будут удалены без возможности восстановления. Удалить?"),
    "清空" to listOf("Clear", "消去", "지우기", "Borrar", "Effacer", "Löschen", "Очистить"),
    "已清空全部记账数据" to listOf("All ledger data cleared", "すべての記録データを消去しました", "모든 기록 데이터를 지웠습니다", "Se borraron todos los datos", "Toutes les données ont été effacées", "Alle Daten wurden gelöscht", "Все данные удалены"),

    "种已保存" to listOf("saved", "件保存済み", "건 저장됨", "guardadas", "enregistrées", "gespeichert", "сохранено"),
    "已保存" to listOf("Saved", "保存済み", "저장됨", "Guardado", "Enregistré", "Gespeichert", "Сохранено"),
    "已添加" to listOf("Added", "追加済み", "추가됨", "Añadido", "Ajouté", "Hinzugefügt", "Добавлено"),
    "已导入" to listOf("Imported", "読み込み済み", "가져옴", "Importados", "Importés", "Importiert", "Импортировано"),
    "笔账单" to listOf("entries", "件の記録", "건의 기록", "movimientos", "opérations", "Einträge", "записей"),
    "账单已导出为" to listOf("Statement exported as", "明細を書き出しました: ", "명세서를 내보냈습니다: ", "Movimientos exportados como", "Relevé exporté en", "Kontoauszug exportiert als", "Выписка экспортирована как"),
    "导出失败" to listOf("Export failed", "書き出しに失敗", "내보내기 실패", "Error de exportación", "Échec de l'export", "Export fehlgeschlagen", "Ошибка экспорта"),
    "文件是空的，或者没有读取权限" to listOf("File is empty or cannot be read", "ファイルが空か、読み取れません", "파일이 비었거나 읽을 수 없습니다", "Archivo vacío o sin acceso", "Fichier vide ou illisible", "Datei leer oder nicht lesbar", "Файл пуст или недоступен"),
    "文件格式不对：没找到表头（需要包含交易时间/日期、收/支/类型、金额）" to listOf("Wrong format: no header found (needs date, income/expense/type, amount)", "形式が正しくありません：見出しが見つかりません（取引時間/日付、収支/種類、金額が必要）", "형식이 올바르지 않습니다: 헤더를 찾을 수 없음(거래 시간/날짜, 수입/지출/유형, 금액 필요)", "Formato incorrecto: falta cabecera (fecha, tipo, importe)", "Format incorrect : en-tête introuvable (date, type, montant)", "Falsches Format: keine Kopfzeile (Datum, Typ, Betrag)", "Неверный формат: нет заголовка (дата, тип, сумма)"),
    "读取失败：" to listOf("Read failed: ", "読み取り失敗：", "읽기 실패: ", "Error de lectura: ", "Échec de lecture : ", "Lesen fehlgeschlagen: ", "Ошибка чтения: "),
    "已开启每日 20:00 记账提醒" to listOf("Daily 20:00 reminder enabled", "毎日20:00の記録リマインダーを有効にしました", "매일 20:00 기록 알림을 켰습니다", "Aviso diario 20:00 activado", "Rappel quotidien 20:00 activé", "Tägliche 20:00-Erinnerung aktiviert", "Напоминание в 20:00 включено"),
    "未授权通知，提醒保持关闭" to listOf("Notifications denied; reminder stays off", "通知が許可されていないため、リマインダーはオフのままです", "알림 권한이 없어 알림은 꺼진 상태입니다", "Sin permisos; aviso desactivado", "Notifications refusées ; rappel inactif", "Benachrichtigung verweigert; Erinnerung aus", "Уведомления запрещены; напоминание выключено"),
    "本月共记" to listOf("This month", "今月合計", "이번 달 합계", "Este mes", "Ce mois", "Dieser Monat", "В этом месяце"),
    "笔 · 账本只在本机" to listOf("entries · on-device only", "件 · 端末内のみ", "건 · 이 기기에만", "movimientos · solo en este dispositivo", "opérations · uniquement sur l'appareil", "Einträge · nur auf diesem Gerät", "записей · только на устройстве"),
    "记账本" to listOf("Ledger", "帳簿", "가계부", "Libro", "Carnet", "Haushaltsbuch", "Журнал"),
    "今天" to listOf("Today", "今日", "오늘", "Hoy", "Aujourd'hui", "Heute", "Сегодня"),
    "昨天" to listOf("Yesterday", "昨日", "어제", "Ayer", "Hier", "Gestern", "Вчера"),
    "餐饮" to listOf("Food", "食事", "식비", "Comida", "Alimentation", "Essen", "Еда"),
    "交通" to listOf("Transport", "交通", "교통", "Transporte", "Transport", "Transport", "Транспорт"),
    "购物" to listOf("Shopping", "買い物", "쇼핑", "Compras", "Achats", "Einkaufen", "Покупки"),
    "居住" to listOf("Housing", "住居", "주거", "Vivienda", "Logement", "Wohnen", "Жильё"),
    "住房" to listOf("Housing", "住居", "주거", "Vivienda", "Logement", "Wohnen", "Жильё"),
    "手动记账" to listOf("Manual entry", "手動記録", "수동 기록", "Registro manual", "Saisie manuelle", "Manuell erfasst", "Ручная запись"),
    "支付宝自动记账" to listOf("Alipay auto", "Alipay 自動", "Alipay 자동", "Alipay automático", "Alipay auto", "Alipay automatisch", "Alipay автоматически"),
    "短信自动记账" to listOf("SMS auto", "SMS 自動", "SMS 자동", "SMS automático", "SMS auto", "SMS automatisch", "SMS автоматически"),
    "微信自动记账" to listOf("WeChat auto", "WeChat 自動", "WeChat 자동", "WeChat automático", "WeChat auto", "WeChat automatisch", "WeChat автоматически"),
    "医疗健康" to listOf("Medical", "医療・健康", "의료·건강", "Salud", "Santé", "Gesundheit", "Здоровье"),
    "教育学习" to listOf("Education", "教育・学習", "교육·학습", "Educación", "Éducation", "Bildung", "Образование"),
    "人情往来" to listOf("Gifts & social", "付き合い", "인정·교류", "Regalos y social", "Cadeaux et social", "Geschenke & Soziales", "Подарки и общение"),
    "通讯" to listOf("Communication", "通信", "통신", "Comunicación", "Communication", "Kommunikation", "Связь"),
    "金融保险" to listOf("Finance & insurance", "金融・保険", "금융·보험", "Finanzas y seguros", "Finance et assurance", "Finanzen & Versicherung", "Финансы и страхование"),
    "其他支出" to listOf("Other expenses", "その他支出", "기타 지출", "Otros gastos", "Autres dépenses", "Sonstige Ausgaben", "Прочие расходы"),
    "职业收入" to listOf("Salary", "給与収入", "급여 수입", "Ingresos laborales", "Revenus du travail", "Arbeitseinkommen", "Трудовой доход"),
    "理财收入" to listOf("Investment income", "投資収入", "투자 수익", "Ingresos de inversión", "Revenus d’investissement", "Anlageeinkommen", "Инвестиционный доход"),
    "副业收入" to listOf("Side income", "副業収入", "부업 수익", "Ingresos extra", "Revenus annexes", "Nebeneinkommen", "Дополнительный доход"),
    "其他收入" to listOf("Other income", "その他収入", "기타 수입", "Otros ingresos", "Autres revenus", "Sonstige Einnahmen", "Прочие доходы"),
    "娱乐" to listOf("Entertainment", "娯楽", "엔터테인먼트", "Ocio", "Loisirs", "Unterhaltung", "Развлечения"),
    "语言" to listOf("Language", "言語", "언어", "Idioma", "Langue", "Sprache", "Язык"),
    "界面语言" to listOf("Display language", "表示言語", "표시 언어", "Idioma de la app", "Langue de l'interface", "App-Sprache", "Язык интерфейса"),
    "选择语言" to listOf("Select language", "言語を選択", "언어 선택", "Elegir idioma", "Choisir la langue", "Sprache wählen", "Выбрать язык"),
    "跟随你的习惯切换，立即全局生效" to listOf("Switch anytime — applies everywhere instantly", "お好みで切り替え、すぐに全体へ反映", "원하는 언어로 전환하면 즉시 전체 적용", "Cambia cuando quieras; se aplica al instante", "Changez à tout moment ; effet immédiat", "Jederzeit wechseln, sofort überall", "Переключайте в любое время — сразу везде"),
    "人民币" to listOf("Chinese Yuan", "人民元", "인민폐", "Yuan chino", "Yuan chinois", "Renminbi", "Юань"),
    "美元" to listOf("US Dollar", "米ドル", "미국 달러", "Dólar EE.UU.", "Dollar US", "US-Dollar", "Доллар США"),
    "欧元" to listOf("Euro", "ユーロ", "유로", "Euro", "Euro", "Euro", "Евро"),
    "日元" to listOf("Japanese Yen", "日本円", "일본 엔", "Yen japonés", "Yen japonais", "Japanischer Yen", "Иена"),
    "英镑" to listOf("British Pound", "英ポンド", "영국 파운드", "Libra esterlina", "Livre sterling", "Britisches Pfund", "Фунт стерлингов"),
    "港币" to listOf("Hong Kong Dollar", "香港ドル", "홍콩 달러", "Dólar de HK", "Dollar de HK", "Hongkong-Dollar", "Гонконгский доллар"),
    "新台币" to listOf("New Taiwan Dollar", "台湾ドル", "대만 달러", "Nuevo dólar taiwanés", "Nouveau dollar de Taïwan", "Neuer Taiwan-Dollar", "Тайваньский доллар"),
    "韩元" to listOf("Korean Won", "韓国ウォン", "한국 원", "Won coreano", "Won coréen", "Südkoreanischer Won", "Вона"),
    "新加坡元" to listOf("Singapore Dollar", "シンガポールドル", "싱가포르 달러", "Dólar de Singapur", "Dollar de Singapour", "Singapur-Dollar", "Сингапурский доллар"),
    "澳大利亚元" to listOf("Australian Dollar", "豪ドル", "호주 달러", "Dólar australiano", "Dollar australien", "Australischer Dollar", "Австралийский доллар"),
    "加拿大元" to listOf("Canadian Dollar", "カナダドル", "캐나다 달러", "Dólar canadiense", "Dollar canadien", "Kanadischer Dollar", "Канадский доллар"),
    "泰铢" to listOf("Thai Baht", "タイバーツ", "태국 바트", "Baht tailandés", "Baht thaï", "Thailändischer Baht", "Тайский бат"),
    "可选，记录更多细节" to listOf("Optional — add more details", "任意で詳細を記録", "선택 사항, 자세히 기록", "Opcional: más detalles", "Facultatif : plus de détails", "Optional – mehr Details", "Необязательно — подробнее"),
    "例如：午餐 · 公司楼下" to listOf("e.g. Lunch downtown", "例：ランチ · 会社の下", "예: 점심 · 회사 앞", "Ej.: Comida · oficina", "Ex. : Déjeuner · bureau", "z. B. Mittagessen · Büro", "напр. Обед · офис"),
    "分类占比" to listOf("category share", "カテゴリ比率", "카테고리 비중", "por categoría", "par catégorie", "Kategorieanteil", "доля категорий"),
    "已更新" to listOf("Updated", "更新済み", "업데이트됨", "Actualizado", "Actualisé", "Aktualisiert", "Обновлено"),
    "总消费 · CNY" to listOf("Total spent · CNY", "総支出 · CNY", "총지출 · CNY", "Gasto total · CNY", "Total dépensé · CNY", "Gesamtausgaben · CNY", "Всего расходов · CNY"),
    "账单" to listOf("Transactions", "明細", "내역", "Movimientos", "Opérations", "Umsätze", "Операции"),
    "全部账单" to listOf("All entries", "すべての記録", "전체 내역", "Todos los movimientos", "Toutes les opérations", "Alle Einträge", "Все записи"),
    "近 7 天" to listOf("Last 7 days", "直近7日", "최근 7일", "Últimos 7 días", "7 derniers jours", "Letzte 7 Tage", "Последние 7 дней"),
    "最近 7 天还没有账目，去「账单」页查看全部记录。" to listOf("No entries in the last 7 days. Open “Bills” for all records.", "直近7日は記録がありません。「明細」ですべて確認できます。", "최근 7일 기록이 없습니다. 「내역」에서 전체를 확인하세요.", "Sin movimientos en 7 días. Consulta «Movimientos».", "Aucune opération sur 7 jours. Voir « Relevé ».", "Keine Einträge in 7 Tagen. Alle unter „Abrechnung“.", "Нет записей за 7 дней. Все — в «Выписке»."),
    "最近 7 天没有匹配「" to listOf("No matches in the last 7 days for “", "直近7日に一致する「", "최근 7일 내 「", "Sin coincidencias en 7 días para «", "Aucun résultat sur 7 jours pour «", "Keine Treffer in 7 Tagen für „", "Нет совпадений за 7 дней для «"),
    "」的账目。" to listOf("” entries.", "」の記録はありません。", "」 기록이 없습니다.", "» movimientos.", " » opérations.", "“ Einträge.", "» записей."),
    "笔" to listOf("entries", "件", "건", "movimientos", "opérations", "Einträge", "записей"),
    " 笔" to listOf(" entries", " 件", " 건", " movimientos", " opérations", " Einträge", " записей"),
    "按日期分组" to listOf("grouped by date", "日付ごと", "날짜별 그룹", "agrupado por fecha", "groupé par date", "nach Datum gruppiert", "по датам"),
    " · 按日期分组" to listOf(" · grouped by date", " · 日付ごと", " · 날짜별 그룹", " · agrupado por fecha", " · groupé par date", " · nach Datum gruppiert", " · по датам"),
    "共 " to listOf("", "", "", "", "", "", ""),
    "周日至周六" to listOf("", "", "", "", "", "", ""),
    "周日" to listOf("Sun", "日", "일", "Dom", "Dim", "So", "Вс"),
    "周一" to listOf("Mon", "月", "월", "Lun", "Lun", "Mo", "Пн"),
    "周二" to listOf("Tue", "火", "화", "Mar", "Mar", "Di", "Вт"),
    "周三" to listOf("Wed", "水", "수", "Mié", "Mer", "Mi", "Ср"),
    "周四" to listOf("Thu", "木", "목", "Jue", "Jeu", "Do", "Чт"),
    "周五" to listOf("Fri", "金", "금", "Vie", "Ven", "Fr", "Пт"),
    "周六" to listOf("Sat", "土", "토", "Sáb", "Sam", "Sa", "Сб"),
    "还没有账目，去首页记一笔。" to listOf("No entries yet. Add one on Home.", "まだ記録がありません。ホームから追加してください。", "기록이 없습니다. 홈에서 추가하세요.", "Sin movimientos. Añade uno en Inicio.", "Aucune opération. Ajoutez-en sur l'accueil.", "Noch keine Einträge. Auf Start hinzufügen.", "Записей нет. Добавьте на главной."),
    "账单" to listOf("Transactions", "明細", "내역", "Movimientos", "Opérations", "Umsätze", "Операции"),
    "消费金额" to listOf("Amount spent", "支出額", "지출 금액", "Importe gastado", "Montant dépensé", "Ausgabenbetrag", "Сумма расхода"),
    "收入金额" to listOf("Amount received", "収入額", "수입 금액", "Importe recibido", "Montant reçu", "Einnahmebetrag", "Сумма дохода"),
    "记账时间" to listOf("Recorded at", "記録日時", "기록 시간", "Fecha y hora", "Date et heure", "Erfasst am", "Время записи"),
    "备注" to listOf("Note", "メモ", "메모", "Nota", "Note", "Notiz", "Заметка"),
    "无备注" to listOf("No note", "メモなし", "메모 없음", "Sin nota", "Aucune note", "Keine Notiz", "Без заметки"),
    "编辑" to listOf("Edit", "編集", "수정", "Editar", "Modifier", "Bearbeiten", "Изменить"),
    "原金额" to listOf("Original amount", "元の金額", "원래 금액", "Importe original", "Montant d'origine", "Originalbetrag", "Исходная сумма"),
    "多币种记账" to listOf("Multi-currency", "多通貨記録", "다중 통화 기록", "Multimoneda", "Multi-devises", "Mehrere Währungen", "Мультивалютная запись"),
    "输入人民币，按所选币种换算" to listOf("Enter CNY, converted to your chosen currency", "人民元を入力し、選択した通貨に換算", "인민폐를 입력하면 선택한 통화로 환산", "Introduce CNY y convierte a la moneda elegida", "Saisissez des CNY, convertis en devise choisie", "CNY eingeben, in gewählte Währung umrechnen", "Введите юани — пересчёт в выбранную валюту"),
    "自定义" to listOf("Custom", "カスタム", "사용자 지정", "Personalizado", "Personnalisé", "Eigene", "Своя"),
    "自定义分类" to listOf("Custom category", "カスタムカテゴリ", "사용자 카테고리", "Categoría personalizada", "Catégorie personnalisée", "Eigene Kategorie", "Своя категория"),
    "只用于这一笔，保存后不会保留" to listOf("Only for this entry — not kept after saving", "この1件のみ・保存後は残りません", "이번 기록에만 사용 · 저장 후 유지되지 않음", "Solo para este movimiento; no se guarda", "Pour cette opération seulement, non conservée", "Nur für diesen Eintrag – wird nicht gespeichert", "Только для этой записи — не сохраняется"),
    "例如：宠物、学费" to listOf("e.g. Pets, tuition", "例：ペット、学費", "예: 반려동물, 학비", "Ej.: mascotas, matrícula", "Ex. : animaux, scolarité", "z. B. Haustier, Studiengebühren", "напр. Питомцы, обучение"),
    "确定" to listOf("OK", "決定", "확인", "Aceptar", "OK", "OK", "ОК"),
    "点卡片查看详情 · 左滑删除" to listOf("Tap for details · Swipe left to delete", "タップで詳細 · 左スワイプで削除", "탭하여 상세 · 왼쪽으로 밀어 삭제", "Toca para detalles · Desliza para borrar", "Touchez pour les détails · Glissez pour supprimer", "Tippen für Details · Links wischen zum Löschen", "Нажмите для деталей · Смахните влево для удаления"),
    "换算目标币种" to listOf("Convert to", "換算先の通貨", "환산 대상 통화", "Convertir a", "Convertir en", "Umrechnen in", "Пересчёт в"),
    "金额 · 人民币" to listOf("Amount · CNY", "金額 · 人民元", "금액 · 인민폐", "Importe · CNY", "Montant · CNY", "Betrag · CNY", "Сумма · юани"),
    "输入人民币，换算为你选的币种" to listOf("Enter CNY; convert to your chosen currency", "人民元を入力し、選択通貨に換算", "인민폐 입력 후 선택 통화로 환산", "Introduce CNY y convierte a tu moneda", "Saisissez des CNY et convertissez", "CNY eingeben und umrechnen", "Введите юани и пересчитайте"),
    "换算目标币种是人民币，选择外币后会显示对应换算结果" to listOf("Target is CNY; pick a foreign currency to see its conversion", "換算先は人民元です。外貨を選ぶと結果が表示されます", "환산 대상이 인민폐입니다. 외화를 선택하면 결과가 표시됩니다", "Destino CNY; elige otra divisa para ver el resultado", "Cible CNY ; choisissez une devise pour voir le résultat", "Ziel CNY; Fremdwährung für das Ergebnis wählen", "Цель — юани; выберите валюту для результата"),
    "消费备注" to listOf("Spending note", "支出メモ", "지출 메모", "Nota del gasto", "Note de dépense", "Ausgabenotiz", "Заметка о расходе"),
    "收入备注" to listOf("Income note", "収入メモ", "수입 메모", "Nota de ingreso", "Note de revenu", "Einnahmenotiz", "Заметка о доходе"),
    "消费渠道" to listOf("Payment channel", "支払い方法", "결제 채널", "Canal de pago", "Canal de paiement", "Zahlungskanal", "Канал оплаты"),
    "收入渠道" to listOf("Income channel", "収入チャネル", "수입 채널", "Canal de ingreso", "Canal de revenu", "Einnahmekanal", "Канал дохода"),
    "输入后点确定，内容会写回这笔账目" to listOf("Enter text and tap OK to update this entry", "入力して決定するとこの記録に反映されます", "입력 후 확인하면 이 기록에 반영됩니다", "Escribe y pulsa Aceptar para aplicarlo", "Saisissez puis OK pour appliquer", "Eingeben und mit OK übernehmen", "Введите и нажмите ОК"),
    "例如：微信支付、信用卡、现金" to listOf("e.g. WeChat Pay, card, cash", "例：WeChat Pay、カード、現金", "예: 위챗페이, 카드, 현금", "Ej.: WeChat Pay, tarjeta, efectivo", "Ex. : WeChat Pay, carte, espèces", "z. B. WeChat Pay, Karte, Bargeld", "напр. WeChat Pay, карта, наличные"),
    "未填写" to listOf("Not provided", "未入力", "미입력", "Sin completar", "Non renseigné", "Nicht angegeben", "Не указано"),
    "汇率 API" to listOf("Exchange rate API", "為替レート API", "환율 API", "API de tipos de cambio", "API de taux de change", "Wechselkurs-API", "API курсов валют"),
    "汇率 API 设置" to listOf("Exchange rate API settings", "為替レート API 設定", "환율 API 설정", "Ajustes de la API de tipos de cambio", "Réglages de l'API de taux de change", "Wechselkurs-API-Einstellungen", "Настройки API курсов валют"),
    "双币种记账只使用这个接口的实时汇率，不再使用内置汇率" to listOf("Dual-currency entries use only this API's live rates, not built-in rates", "多通貨記録はこの API のリアルタイムレートのみを使用し、内蔵レートは使いません", "다중 통화 기록은 이 API의 실시간 환율만 사용하며 내장 환율은 사용하지 않습니다", "Los registros multimoneda usan solo los tipos en vivo de esta API, no los integrados", "Les écritures multidevises utilisent uniquement les taux en direct de cette API, pas les taux intégrés", "Mehrwährungs-Einträge nutzen nur Live-Kurse dieser API, keine integrierten Kurse", "Мультивалютные записи используют только текущие курсы этого API, а не встроенные"),
    "接口地址" to listOf("API endpoint", "API エンドポイント", "API 주소", "URL de la API", "URL de l'API", "API-Adresse", "Адрес API"),
    "API Key（可选）" to listOf("API key (optional)", "API キー（任意）", "API 키(선택)", "Clave API (opcional)", "Clé API (facultatif)", "API-Schlüssel (optional)", "Ключ API (необязательно)"),
    "部分接口需要，不需要可留空" to listOf("Some APIs require it; leave blank if not needed", "一部の API で必要。不要なら空欄", "일부 API에서 필요하며, 불필요하면 비워두세요", "Algunas API lo requieren; déjalo vacío si no hace falta", "Certaines API l'exigent ; laissez vide si inutile", "Manche APIs benötigen ihn; sonst leer lassen", "Некоторым API нужен ключ; иначе оставьте пустым"),
    "支持 base / base_code 与 rates / conversion_rates 结构；地址可用 {base}、{key} 占位。" to listOf("Supports base / base_code and rates / conversion_rates; the endpoint may use {base} and {key} placeholders.", "base / base_code と rates / conversion_rates 構造に対応。URL では {base}、{key} を使用可能。", "base / base_code 및 rates / conversion_rates 구조를 지원하며, 주소에 {base}, {key}를 사용할 수 있습니다.", "Compatible con base / base_code y rates / conversion_rates; la URL puede usar {base} y {key}.", "Compatible avec base / base_code et rates / conversion_rates ; l'URL peut utiliser {base} et {key}.", "Unterstützt base / base_code und rates / conversion_rates; URL kann {base} und {key} nutzen.", "Поддерживаются структуры base / base_code и rates / conversion_rates; в адресе можно использовать {base} и {key}."),
    "请输入 http:// 或 https:// 开头的接口地址" to listOf("Enter an API URL starting with http:// or https://", "http:// または https:// で始まる API URL を入力してください", "http:// 또는 https://로 시작하는 API 주소를 입력하세요", "Introduce una URL que empiece por http:// o https://", "Saisissez une URL commençant par http:// ou https://", "Gib eine API-Adresse ein, die mit http:// oder https:// beginnt", "Введите адрес API, начинающийся с http:// или https://"),
    "保存并刷新" to listOf("Save and refresh", "保存して更新", "저장 및 새로고침", "Guardar y actualizar", "Enregistrer et actualiser", "Speichern und aktualisieren", "Сохранить и обновить"),
    "未配置" to listOf("Not set", "未設定", "설정 안 됨", "Sin configurar", "Non configuré", "Nicht eingerichtet", "Не настроено"),
    "已配置" to listOf("Configured", "設定済み", "설정됨", "Configurado", "Configuré", "Eingerichtet", "Настроено"),
    "未配置汇率 API" to listOf("Exchange rate API not configured", "為替レート API が未設定です", "환율 API가 설정되지 않았습니다", "API de tipos de cambio sin configurar", "API de taux de change non configurée", "Wechselkurs-API nicht eingerichtet", "API курсов валют не настроен"),
    "已保存汇率 API，正在刷新" to listOf("Exchange rate API saved, refreshing", "為替レート API を保存しました。更新中", "환율 API를 저장했습니다. 새로고침 중", "API de tipos de cambio guardada; actualizando", "API de taux de change enregistrée ; actualisation", "Wechselkurs-API gespeichert; wird aktualisiert", "API курсов валют сохранён; обновление"),
    "汇率快照" to listOf("Rate snapshot", "レートスナップショット", "환율 스냅샷", "Instantánea del tipo", "Aperçu du taux", "Kurs-Snapshot", "Снимок курса"),
    "已使用手动汇率" to listOf("Using manual rate", "手動レートを使用中", "수동 환율 사용 중", "Usando tipo manual", "Taux manuel utilisé", "Manueller Kurs aktiv", "Используется ручной курс"),
    "自动汇率" to listOf("Automatic rate", "自動レート", "자동 환율", "Tipo automático", "Taux automatique", "Automatischer Kurs", "Автоматический курс"),
    "恢复自动" to listOf("Reset to auto", "自動に戻す", "자동으로 복원", "Volver a automático", "Revenir à l'auto", "Auf Auto zurücksetzen", "Вернуть авто"),
    "输入 {from}，按 {to} 换算" to listOf("Enter {from}, converted to {to}", "{from} を入力し、{to} に換算", "{from} 입력 후 {to}로 환산", "Introduce {from} y convierte a {to}", "Saisissez {from}, converti en {to}", "{from} eingeben, in {to} umrechnen", "Введите {from} — пересчёт в {to}"),
    "未获取到汇率，请先在「我的」配置汇率 API" to listOf("No rate yet. Set up the exchange rate API under Profile first", "レート未取得。「マイページ」で為替レート API を設定してください", "환율을 가져오지 못했습니다. 먼저 '내 정보'에서 환율 API를 설정하세요", "Sin tipo de cambio. Configura la API en «Mi perfil»", "Aucun taux. Configurez l'API dans « Mon profil »", "Kein Kurs. Richte die API unter „Profil“ ein", "Курс не получен. Настройте API в разделе «Профиль»"),
    "记账币种与目标币种相同，按 1:1 显示" to listOf("Source and target currencies match; shown 1:1", "記録通貨と換算先が同じため 1:1 で表示", "기록 통화와 대상 통화가 같아 1:1로 표시", "La moneda de origen y destino coinciden; se muestra 1:1", "Devise source et cible identiques ; affichage 1:1", "Ausgangs- und Zielwährung sind gleich; Anzeige 1:1", "Исходная и целевая валюты совпадают; показ 1:1"),
    "笔数" to listOf("entries", "件", "건", "movimientos", "opérations", "Einträge", "записей"),
    "共 {n} 笔" to listOf("{n} entries", "全 {n} 件", "총 {n}건", "{n} movimientos", "{n} opérations", "Insgesamt {n}", "Всего {n}"),
    "删除后，历史账单仍会保留。" to listOf("Historical entries using it will be kept.", "この通貨を使った過去の記録は残ります。", "이 통화를 사용한 기존 기록은 유지됩니다.", "Los movimientos históricos se conservarán.", "Les opérations passées seront conservées.", "Bisherige Einträge bleiben erhalten.", "Прежние записи сохранятся."),
    "删除自定义货币？" to listOf("Delete custom currency?", "カスタム通貨を削除しますか？", "사용자 통화를 삭제할까요?", "¿Eliminar la moneda personalizada?", "Supprimer la devise personnalisée ?", "Eigene Währung löschen?", "Удалить свою валюту?"),
    "离线缓存" to listOf("Offline cache", "オフラインキャッシュ", "오프라인 캐시", "Caché sin conexión", "Cache hors ligne", "Offline-Cache", "Офлайн-кеш"),
    "网络不可用" to listOf("Network unavailable", "ネットワーク利用不可", "네트워크를 사용할 수 없음", "Red no disponible", "Réseau indisponible", "Netzwerk nicht verfügbar", "Сеть недоступна"),
    "接口返回失败" to listOf("API request failed", "API が失敗を返しました", "API가 실패를 반환했습니다", "La API devolvió un error", "L'API a renvoyé une erreur", "API meldete einen Fehler", "API вернул ошибку"),
    "接口没有可用汇率" to listOf("API returned no usable rates", "API に利用可能なレートがありません", "API에 사용 가능한 환율이 없습니다", "La API no devolvió tipos utilizables", "L'API n'a renvoyé aucun taux utilisable", "API lieferte keine nutzbaren Kurse", "API не вернул доступных курсов"),
    "接口未返回 CNY 汇率，无法换算" to listOf("API returned no CNY rate; cannot convert", "API が CNY レートを返さないため換算できません", "API가 CNY 환율을 반환하지 않아 환산할 수 없습니다", "La API no devolvió el tipo CNY; no se puede convertir", "L'API n'a pas renvoyé le taux CNY ; conversion impossible", "API lieferte keinen CNY-Kurs; Umrechnung nicht möglich", "API не вернул курс CNY; пересчёт невозможен"),
    "个人资料设置" to listOf("Profile settings", "プロフィール設定", "프로필 설정", "Ajustes de perfil", "Paramètres du profil", "Profil-Einstellungen", "Настройки профиля"),
    "个人资料" to listOf("Profile", "プロフィール", "프로필", "Perfil", "Profil", "Profil", "Профиль"),
    "头像颜色" to listOf("Avatar color", "アバターの色", "아바타 색상", "Color del avatar", "Couleur de l'avatar", "Avatarfarbe", "Цвет аватара"),
    "昵称" to listOf("Nickname", "ニックネーム", "닉네임", "Apodo", "Pseudo", "Spitzname", "Никнейм"),
    "输入昵称" to listOf("Enter nickname", "ニックネームを入力", "닉네임 입력", "Introduce un apodo", "Saisir un pseudo", "Spitznamen eingeben", "Введите никнейм"),
    "记账人" to listOf("Bookkeeper", "記帳者", "기록자", "Registrador", "Comptable", "Buchhalter", "Счётчик"),
    "还没有接口，点击下方按钮添加。" to listOf("No API yet. Tap below to add one.", "API はまだありません。下のボタンから追加してください。", "아직 API가 없습니다. 아래 버튼으로 추가하세요.", "Aún no hay API. Añade una abajo.", "Aucune API. Ajoutez-en une ci-dessous.", "Noch keine API. Unten hinzufügen.", "API пока нет. Добавьте ниже."),
    "可配置多个接口，点击勾选启用其中一个" to listOf("Add multiple APIs; tick one to use", "複数の API を追加し、1 つをチェックして有効化", "여러 API를 추가하고 하나를 선택해 사용", "Añade varias API y marca una para usar", "Ajoutez plusieurs API et cochez celle à utiliser", "Mehrere APIs hinzufügen und eine aktivieren", "Добавьте несколько API и отметьте одну"),
    "已启用" to listOf("Enabled", "有効", "사용 중", "Activada", "Activée", "Aktiv", "Включено"),
    " 个接口" to listOf(" APIs", " 個の API", "개 API", " API", " API", " APIs", " API"),
    "启用中" to listOf("Enabled", "有効", "사용 중", "Activa", "Active", "Aktiv", "Включено"),
    "添加接口" to listOf("Add API", "API を追加", "API 추가", "Añadir API", "Ajouter une API", "API hinzufügen", "Добавить API"),
    "＋ 添加接口" to listOf("＋ Add API", "＋ API を追加", "＋ API 추가", "＋ Añadir API", "＋ Ajouter une API", "＋ API hinzufügen", "＋ Добавить API"),
    "名称（可选）" to listOf("Name (optional)", "名前（任意）", "이름(선택)", "Nombre (opcional)", "Nom (facultatif)", "Name (optional)", "Название (необязательно)"),
    "不需要可留空" to listOf("Leave blank if not needed", "不要なら空欄", "필요 없으면 비워두세요", "Déjalo vacío si no hace falta", "Laissez vide si inutile", "Leer lassen, falls nicht nötig", "Оставьте пустым, если не нужно"),
    "删除接口？" to listOf("Delete this API?", "この API を削除しますか？", "이 API를 삭제할까요?", "¿Eliminar esta API?", "Supprimer cette API ?", "Diese API löschen?", "Удалить этот API?"),
    "删除后，汇率刷新将不再使用这个接口。" to listOf("Rate refresh will no longer use this API.", "削除後、レート更新ではこの API を使用しません。", "삭제 후 환율 새로고침에 이 API를 사용하지 않습니다.", "La actualización de tipos ya no usará esta API.", "L'actualisation des taux n'utilisera plus cette API.", "Die Kursaktualisierung nutzt diese API nicht mehr.", "Обновление курсов больше не будет использовать этот API."),
    "基准货币" to listOf("Base currency", "基準通貨", "기준 통화", "Moneda base", "Devise de base", "Basiswährung", "Базовая валюта"),
    "基准货币 · 点击切换" to listOf("Base currency · tap to change", "基準通貨 · タップで変更", "기준 통화 · 눌러서 변경", "Moneda base · toca para cambiar", "Devise de base · touchez pour changer", "Basiswährung · tippen zum Wechseln", "Базовая валюта · нажмите для смены"),
    "点击切换" to listOf("Tap to change", "タップで変更", "눌러서 변경", "Toca para cambiar", "Touchez pour changer", "Tippen zum Wechseln", "Нажмите для смены"),
    "全球货币汇率" to listOf("Global exchange rates", "世界の為替レート", "전 세계 환율", "Tipos de cambio globales", "Taux de change mondiaux", "Globale Wechselkurse", "Мировые курсы валют"),
    "汇率仅供参考，以当日为准" to listOf("Rates are for reference only and subject to the day's rate", "レートは参考値です。当日のレートが優先されます", "환율은 참고용이며 당일 환율이 우선합니다", "Tipos solo de referencia; prevalece el del día", "Taux indicatifs ; le taux du jour prévaut", "Kurse nur zur Referenz; Tageskurs maßgeblich", "Курсы справочные; приоритет — курс дня"),
    "收支报表" to listOf("Income & Expenses", "収支レポート", "수입·지출 보고서", "Informe de ingresos y gastos", "Rapport recettes-dépenses", "Einnahmen-/Ausgabenbericht", "Отчёт доходов и расходов"),
    "总览" to listOf("Overview", "概要", "개요", "Resumen", "Aperçu", "Übersicht", "Обзор"),
    "分类构成" to listOf("Categories", "カテゴリ構成", "카테고리 구성", "Categorías", "Catégories", "Kategorien", "Категории"),
    "月对比" to listOf("Monthly comparison", "月別比較", "월별 비교", "Comparación mensual", "Comparaison mensuelle", "Monatsvergleich", "Сравнение по месяцам"),
    "排行" to listOf("Ranking", "ランキング", "순위", "Ranking", "Classement", "Rangliste", "Рейтинг"),
    "查看全部明细" to listOf("View all details", "すべての明細", "전체 내역 보기", "Ver todos los detalles", "Voir tous les détails", "Alle Details ansehen", "Все подробности"),
    "查看明细 ›" to listOf("Details ›", "明細 ›", "내역 ›", "Detalles ›", "Détails ›", "Details ›", "Подробнее ›"),
    "暂无分类数据" to listOf("No category data", "カテゴリデータなし", "카테고리 데이터 없음", "Sin datos de categoría", "Aucune donnée de catégorie", "Keine Kategoriedaten", "Нет данных по категориям"),
    "暂无数据" to listOf("No data", "データなし", "데이터 없음", "Sin datos", "Aucune donnée", "Keine Daten", "Нет данных"),
    "暂无明细" to listOf("No details", "明細なし", "내역 없음", "Sin detalles", "Aucun détail", "Keine Details", "Нет подробностей"),
    "本期暂无记录" to listOf("No records this period", "今期は記録なし", "이번 기간 기록 없음", "Sin registros este periodo", "Aucune opération sur la période", "Keine Einträge in diesem Zeitraum", "За этот период записей нет"),
    "该分类本期没有可展示的明细" to listOf("No details for this category this period", "このカテゴリの明細はありません", "이 카테고리의 내역이 없습니다", "Sin detalles de esta categoría", "Aucun détail pour cette catégorie", "Keine Details für diese Kategorie", "По этой категории подробностей нет"),
    "该月没有可展示的明细" to listOf("No details for this month", "この月の明細はありません", "이 달의 내역이 없습니다", "Sin detalles este mes", "Aucun détail ce mois-ci", "Keine Details für diesen Monat", "За этот месяц подробностей нет"),
    "点击柱状图可查看对应月份的收支明细" to listOf("Tap a bar to view that month's details", "棒をタップして月の明細を表示", "막대를 눌러 해당 월 내역 보기", "Toca una barra para ver el mes", "Touchez une barre pour voir le mois", "Balken antippen für Monatsdetails", "Нажмите столбец, чтобы увидеть месяц"),
    "自定义报表统计区间" to listOf("Custom report range", "カスタム集計期間", "사용자 보고서 기간", "Rango personalizado", "Période personnalisée", "Benutzerdefinierter Zeitraum", "Свой период отчёта"),
    "分别选择起始日期和终止日期" to listOf("Select start and end dates", "開始日と終了日を選択", "시작일과 종료일 선택", "Elige fecha inicial y final", "Choisir les dates de début et de fin", "Start- und Enddatum wählen", "Выберите начальную и конечную даты"),
    "起始日期" to listOf("Start date", "開始日", "시작일", "Fecha inicial", "Date de début", "Startdatum", "Начальная дата"),
    "终止日期" to listOf("End date", "終了日", "종료일", "Fecha final", "Date de fin", "Enddatum", "Конечная дата"),
    "选择日期范围" to listOf("Select date range", "日付範囲を選択", "날짜 범위 선택", "Elegir rango de fechas", "Choisir la période", "Zeitraum wählen", "Выберите период"),
    "选择日期" to listOf("Select date", "日付を選択", "날짜 선택", "Elegir fecha", "Choisir une date", "Datum wählen", "Выбрать дату"),
    "选择月份" to listOf("Select month", "月を選択", "월 선택", "Elegir mes", "Choisir le mois", "Monat wählen", "Выбрать месяц"),
    "选择年份" to listOf("Select year", "年を選択", "연도 선택", "Elegir año", "Choisir l'année", "Jahr wählen", "Выбрать год"),
    "选择一周" to listOf("Select week", "週を選択", "주 선택", "Elegir semana", "Choisir la semaine", "Woche wählen", "Выбрать неделю"),
    "已选择" to listOf("Selected", "選択済み", "선택됨", "Seleccionado", "Sélectionné", "Ausgewählt", "Выбрано"),
    "周报" to listOf("Weekly", "週報", "주간", "Semanal", "Hebdo", "Woche", "Неделя"),
    "月报" to listOf("Monthly", "月報", "월간", "Mensual", "Mensuel", "Monat", "Месяц"),
    "年报" to listOf("Yearly", "年報", "연간", "Anual", "Annuel", "Jahr", "Год"),
    "查看全部 " to listOf("View all ", "すべて表示 ", "전체 보기 ", "Ver todos ", "Voir tout ", "Alle ansehen ", "Все "),
    " 笔 ›" to listOf(" entries ›", " 件 ›", " 건 ›", " movimientos ›", " opérations ›", " Einträge ›", " записей ›"),
    "对比" to listOf(" comparison", "比較", " 비교", " comparación", " comparaison", " Vergleich", " сравнение"),
    "，查看全部明细" to listOf(", view all details", "、すべての明細", ", 전체 내역 보기", ", ver todos", ", voir tout", ", alle Details", ", все подробности"),
    "外币币种" to listOf("Foreign currency", "外貨", "외화", "Moneda extranjera", "Devise étrangère", "Fremdwährung", "Иностранная валюта"),
    "选择二级分类" to listOf("Select subcategory", "サブカテゴリを選択", "하위 카테고리 선택", "Elegir subcategoría", "Choisir une sous-catégorie", "Unterkategorie wählen", "Выбрать подкатегорию"),
    "该区间没有可展示的明细" to listOf("No details in this range", "この期間に明細はありません", "이 기간에 내역이 없습니다", "Sin detalles en este rango", "Aucun détail sur cette période", "Keine Details in diesem Zeitraum", "За этот период подробностей нет"),
    "点击柱状图可查看对应区间明细" to listOf("Tap a bar to view details for that range", "棒をタップして期間の明細を表示", "막대를 눌러 해당 기간 내역 보기", "Toca una barra para ver el rango", "Touchez une barre pour voir la période", "Balken antippen für Zeitraumdetails", "Нажмите столбец, чтобы увидеть период"),
    "文件格式" to listOf("File format", "ファイル形式", "파일 형식", "Formato de archivo", "Format de fichier", "Dateiformat", "Формат файла"),
    "选择统计周期和文件格式，仅导出该日期范围内的账单" to listOf("Choose a period and file format; only entries in that date range are exported", "期間とファイル形式を選択。その期間の明細のみ書き出します", "기간과 파일 형식을 선택하면 해당 기간의 내역만 내보냅니다", "Elige el periodo y el formato; solo se exportan los movimientos de ese rango", "Choisissez la période et le format ; seules les opérations de cette période sont exportées", "Zeitraum und Dateiformat wählen; nur Einträge in diesem Zeitraum werden exportiert", "Выберите период и формат файла; экспортируются только записи за этот период"),
    "范围内共" to listOf("In range:", "期間内", "범위 내", "En el rango:", "Sur la période :", "Im Zeitraum:", "За период:"),
    "目标币种" to listOf("Target currency", "対象通貨", "대상 통화", "Moneda destino", "Devise cible", "Zielwährung", "Целевая валюта"),
    "清空全部数据" to listOf("Clear all data", "すべてのデータを消去", "모든 데이터 지우기", "Borrar todos los datos", "Effacer toutes les données", "Alle Daten löschen", "Очистить все данные"),
    "全部数据" to listOf("All data", "すべてのデータ", "모든 데이터", "Todos los datos", "Toutes les données", "Alle Daten", "Все данные"),
    "将删除全部账单、自定义货币、汇率接口、个人资料和语言设置，删除后无法恢复。确定要清空吗？" to listOf("This deletes all entries, custom currencies, rate APIs, profile and language settings. This cannot be undone. Continue?", "すべての明細、カスタム通貨、為替 API、プロフィール、言語設定を削除します。元に戻せません。続行しますか？", "모든 내역, 사용자 통화, 환율 API, 프로필, 언어 설정이 삭제됩니다. 되돌릴 수 없습니다. 계속할까요?", "Se borrarán todos los movimientos, monedas personalizadas, API de tipos, perfil e idioma. No se puede deshacer. ¿Continuar?", "Toutes les opérations, devises personnalisées, API de taux, profil et langue seront supprimées. Action irréversible. Continuer ?", "Alle Einträge, benutzerdefinierten Währungen, Kurs-APIs, Profil- und Spracheinstellungen werden gelöscht. Nicht rückgängig machbar. Fortfahren?", "Будут удалены все записи, пользовательские валюты, API курсов, профиль и язык. Действие необратимо. Продолжить?"),
    "已清空全部数据" to listOf("All data cleared", "すべてのデータを消去しました", "모든 데이터를 지웠습니다", "Todos los datos borrados", "Toutes les données ont été effacées", "Alle Daten gelöscht", "Все данные очищены"),
    "折合" to listOf("≈", "≈", "≈", "≈", "≈", "≈", "≈"),
    "第二币种" to listOf("Second currency", "第2通貨", "두 번째 통화", "Segunda moneda", "Deuxième devise", "Zweite Währung", "Вторая валюта"),
    "每日提醒" to listOf("Daily reminder", "毎日のリマインダー", "매일 알림", "Recordatorio diario", "Rappel quotidien", "Tägliche Erinnerung", "Ежедневное напоминание"),
    "每天 20:00 提醒记账" to listOf("Daily reminder at 20:00", "毎日20:00に記録リマインダー", "매일 20:00 기록 알림", "Aviso diario a las 20:00", "Rappel quotidien à 20:00", "Täglich 20:00 Erinnerung", "Напоминание ежедневно в 20:00"),
    "每天提醒你记账" to listOf("Daily reminder to log your expenses", "毎日、記録を促す通知", "매일 기록을 알려주는 알림", "Recordatorio diario para registrar", "Rappel quotidien pour saisir", "Tägliche Erinnerung zum Erfassen", "Напоминание записывать расходы"),
    "今天的账还没记，花 30 秒记一笔吧。" to listOf("Today's entries are not logged yet. Take 30 seconds to add one.", "今日の記録がまだありません。30秒で1件記録しましょう。", "오늘 기록이 아직 없습니다. 30초만 투자해 기록해 보세요.", "Aún no registraste hoy. Dedica 30 segundos.", "Rien aujourd'hui. Prenez 30 secondes.", "Heute noch nichts erfasst. 30 Sekunden reichen.", "Сегодня ещё нет записей. Займёт 30 секунд."),
    "货币代码" to listOf("Currency code", "通貨コード", "통화 코드", "Código de moneda", "Code de devise", "Währungscode", "Код валюты"),
    "货币符号" to listOf("Currency symbol", "通貨記号", "통화 기호", "Símbolo de moneda", "Symbole de devise", "Währungssymbol", "Символ валюты"),
    "货币名称" to listOf("Currency name", "通貨名", "통화 이름", "Nombre de moneda", "Nom de devise", "Währungsname", "Название валюты"),
    "1 单位 = 多少 CNY" to listOf("1 unit = CNY", "1単位 = CNY", "1단위 = CNY", "1 unidad = CNY", "1 unité = CNY", "1 Einheit = CNY", "1 единица = CNY"),
    "未添加" to listOf("None", "未追加", "없음", "Ninguna", "Aucune", "Keine", "Нет"),
    "自定义货币可与人民币、内置货币一起用于记账，汇率按「1 单位 = 多少人民币」保存。" to listOf("Custom currencies work alongside CNY and built-in currencies. Rates are saved as 1 unit = CNY.", "人民元と組み込み通貨と一緒に使えます。レートは「1単位 = 人民元」で保存します。", "인민폐 및 기본 통화와 함께 사용할 수 있습니다. 환율은 1단위 = CNY로 저장됩니다.", "Se usan junto con CNY y las divisas integradas. Tipo guardado como 1 unidad = CNY.", "Utilisable avec le CNY et les devises intégrées. Taux enregistré comme 1 unité = CNY.", "Nutzbar neben CNY und integrierten Währungen. Kurs als 1 Einheit = CNY.", "Работает вместе с CNY и встроенными валютами. Курс: 1 единица = CNY."),
    "货币代码需为 2–6 位英文字母" to listOf("Code must be 2–6 letters", "コードは英字2〜6文字", "코드는 영문 2~6자", "El código debe tener 2–6 letras", "Code : 2 à 6 lettres", "Code: 2–6 Buchstaben", "Код: 2–6 латинских букв"),
    "该代码已属于内置货币" to listOf("This code is a built-in currency", "このコードは組み込み通貨です", "기본 통화 코드입니다", "Este código ya es una moneda integrada", "Ce code est une devise intégrée", "Dieser Code ist eine eingebaute Währung", "Этот код уже встроенная валюта"),
    "该货币已存在" to listOf("This currency already exists", "この通貨は既に存在します", "이미 존재하는 통화입니다", "Esta moneda ya existe", "Cette devise existe déjà", "Diese Währung existiert bereits", "Эта валюта уже существует"),
    "请填写货币符号" to listOf("Enter a currency symbol", "通貨記号を入力", "통화 기호를 입력하세요", "Introduce un símbolo", "Saisissez un symbole", "Währungssymbol eingeben", "Введите символ валюты"),
    "请填写货币名称" to listOf("Enter a currency name", "通貨名を入力", "통화 이름을 입력하세요", "Introduce un nombre", "Saisissez un nom", "Währungsnamen eingeben", "Введите название валюты"),
    "汇率需大于 0" to listOf("Rate must be greater than 0", "レートは0より大きい必要があります", "환율은 0보다 커야 합니다", "El tipo debe ser mayor que 0", "Le taux doit être supérieur à 0", "Kurs muss über 0 liegen", "Курс должен быть больше 0"),
    "已添加自定义货币" to listOf("Custom currency added", "カスタム通貨を追加しました", "사용자 통화가 추가되었습니다", "Moneda personalizada añadida", "Devise personnalisée ajoutée", "Eigene Währung hinzugefügt", "Валюта добавлена"),

)

object I18n {
    private const val PREFS = "ledger_language"
    private const val KEY = "lang"

    var language by mutableStateOf(AppLanguage.ZH)
        private set
    val isChinese: Boolean get() = language == AppLanguage.ZH || language == AppLanguage.ZH_TW

/** 新增语言的补充翻译，首次使用时从 assets 载入 */
private var EXTRA: Map<String, Map<String, String>> = emptyMap()
private var extraLoaded = false

private fun loadExtra(context: Context) {
    if (extraLoaded) return
    extraLoaded = true
    EXTRA = runCatching {
        context.assets.open("i18n_extra.json").bufferedReader().use { reader ->
            val root = org.json.JSONObject(reader.readText())
            buildMap {
                root.keys().forEach { code ->
                    val obj = root.optJSONObject(code) ?: return@forEach
                    val lang = buildMap {
                        obj.keys().forEach { key -> put(key, obj.optString(key)) }
                    }
                    put(code, lang)
                }
            }
        }
    }.getOrDefault(emptyMap())
}

private fun extraCode(language: AppLanguage): String = when (language) {
    AppLanguage.PT_BR, AppLanguage.PT_PT -> "pt"
    AppLanguage.SR_CYRL -> "sr-Cyrl"
    AppLanguage.SR_LATN -> "sr-Latn"
    else -> {
        val exact = language.code
        if (EXTRA.containsKey(exact)) exact
        else exact.substringBefore("-").takeIf { EXTRA.containsKey(it) } ?: exact
    }
}

/** 新语言优先取本语言翻译，再回退英文，确保不残留中文 */
private fun translated(language: AppLanguage, text: String): String? {
    val code = extraCode(language)
    EXTRA[code]?.get(text)?.takeIf { it.isNotBlank() }?.let { return it }
    return TRANS[text]?.getOrNull(0)
}

private fun english(text: String): String? = TRANS[text]?.getOrNull(0)

private val TW_MAP: Map<Char, Char> = mapOf(
    '与' to '與',
    '业' to '業',
    '东' to '東',
    '两' to '兩',
    '严' to '嚴',
    '个' to '個',
    '为' to '為',
    '义' to '義',
    '乌' to '烏',
    '乐' to '樂',
    '习' to '習',
    '买' to '買',
    '于' to '於',
    '亚' to '亞',
    '从' to '從',
    '会' to '會',
    '伦' to '倫',
    '体' to '體',
    '余' to '餘',
    '储' to '儲',
    '兑' to '兌',
    '兰' to '蘭',
    '关' to '關',
    '兹' to '茲',
    '内' to '內',
    '冈' to '岡',
    '写' to '寫',
    '准' to '準',
    '几' to '幾',
    '击' to '擊',
    '刚' to '剛',
    '删' to '刪',
    '别' to '別',
    '动' to '動',
    '势' to '勢',
    '单' to '單',
    '卖' to '賣',
    '占' to '佔',
    '卢' to '盧',
    '双' to '雙',
    '发' to '發',
    '变' to '變',
    '台' to '臺',
    '号' to '號',
    '后' to '後',
    '启' to '啟',
    '团' to '團',
    '国' to '國',
    '图' to '圖',
    '圆' to '圓',
    '圣' to '聖',
    '坚' to '堅',
    '备' to '備',
    '复' to '復',
    '头' to '頭',
    '娱' to '娛',
    '学' to '學',
    '宝' to '寶',
    '实' to '實',
    '宠' to '寵',
    '宽' to '寬',
    '宾' to '賓',
    '对' to '對',
    '导' to '導',
    '尔' to '爾',
    '层' to '層',
    '届' to '屆',
    '属' to '屬',
    '岛' to '島',
    '币' to '幣',
    '干' to '幹',
    '并' to '並',
    '库' to '庫',
    '应' to '應',
    '开' to '開',
    '异' to '異',
    '弹' to '彈',
    '当' to '當',
    '录' to '錄',
    '态' to '態',
    '总' to '總',
    '悬' to '懸',
    '惯' to '慣',
    '戏' to '戲',
    '托' to '託',
    '抛' to '拋',
    '择' to '擇',
    '挝' to '撾',
    '换' to '換',
    '数' to '數',
    '断' to '斷',
    '无' to '無',
    '时' to '時',
    '显' to '顯',
    '机' to '機',
    '权' to '權',
    '来' to '來',
    '构' to '構',
    '标' to '標',
    '栏' to '欄',
    '楼' to '樓',
    '欧' to '歐',
    '残' to '殘',
    '汇' to '匯',
    '汉' to '漢',
    '汤' to '湯',
    '没' to '沒',
    '济' to '濟',
    '渐' to '漸',
    '游' to '遊',
    '湾' to '灣',
    '点' to '點',
    '环' to '環',
    '现' to '現',
    '电' to '電',
    '盖' to '蓋',
    '码' to '碼',
    '确' to '確',
    '离' to '離',
    '种' to '種',
    '积' to '積',
    '称' to '稱',
    '笔' to '筆',
    '简' to '簡',
    '类' to '類',
    '红' to '紅',
    '约' to '約',
    '纯' to '純',
    '纳' to '納',
    '线' to '線',
    '组' to '組',
    '细' to '細',
    '终' to '終',
    '结' to '結',
    '络' to '絡',
    '统' to '統',
    '维' to '維',
    '缀' to '綴',
    '缅' to '緬',
    '编' to '編',
    '缘' to '緣',
    '网' to '網',
    '罗' to '羅',
    '联' to '聯',
    '节' to '節',
    '苏' to '蘇',
    '莱' to '萊',
    '萨' to '薩',
    '视' to '視',
    '计' to '計',
    '认' to '認',
    '记' to '記',
    '试' to '試',
    '该' to '該',
    '语' to '語',
    '误' to '誤',
    '说' to '說',
    '读' to '讀',
    '谢' to '謝',
    '败' to '敗',
    '账' to '帳',
    '货' to '貨',
    '购' to '購',
    '费' to '費',
    '赖' to '賴',
    '赞' to '贊',
    '趋' to '趨',
    '车' to '車',
    '转' to '轉',
    '软' to '軟',
    '辑' to '輯',
    '输' to '輸',
    '边' to '邊',
    '达' to '達',
    '还' to '還',
    '这' to '這',
    '选' to '選',
    '采' to '採',
    '里' to '裡',
    '钮' to '鈕',
    '铁' to '鐵',
    '铢' to '銖',
    '错' to '錯',
    '镑' to '鎊',
    '门' to '門',
    '闭' to '閉',
    '闲' to '閒',
    '间' to '間',
    '际' to '際',
    '随' to '隨',
    '韩' to '韓',
    '页' to '頁',
    '顶' to '頂',
    '顿' to '頓',
    '频' to '頻',
    '题' to '題',
    '额' to '額',
    '风' to '風',
    '饭' to '飯',
    '饮' to '飲',
    '饰' to '飾',
    '马' to '馬',
    '鲁' to '魯',
    '麦' to '麥'
)

    private fun toTraditional(input: String): String = buildString(input.length) {
        input.forEach { ch -> append(TW_MAP[ch] ?: ch) }
    }

    private val LEGACY = mapOf(
        "zh" to AppLanguage.ZH, "zh-Hans" to AppLanguage.ZH, "zh-Hant" to AppLanguage.ZH_TW, "zh-HK" to AppLanguage.ZH_TW, "zh-TW" to AppLanguage.ZH_TW, "en" to AppLanguage.EN, "ja" to AppLanguage.JA,
        "ko" to AppLanguage.KO, "es" to AppLanguage.ES, "fr" to AppLanguage.FR,
        "de" to AppLanguage.DE, "ru" to AppLanguage.RU
    )

    /**
     * 首次打开（尚无用户选择）跟随系统语言；用户主动切换后以保存值为准。
     * 系统语言不在支持范围时回退英文，避免海外用户看到中文。
     */
    fun init(context: Context) {
        loadExtra(context)
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        if (saved != null) {
            val remembered = AppLanguage.supported.firstOrNull { it.code == saved }
                ?: LEGACY[saved]?.takeIf { it in AppLanguage.supported }
            language = remembered ?: AppLanguage.EN
            return
        }
        val locales = context.resources.configuration.locales
        val detected = systemLanguage((0 until locales.size()).map { locales[it] })
        language = if (detected in AppLanguage.supported) detected else AppLanguage.EN
    }

    /** 把系统 Locale 列表映射为 App 语言，地区变体优先，语言级兜底 */
    internal fun systemLanguage(locales: List<java.util.Locale>): AppLanguage {
        for (locale in locales) {
            val tag = locale.toLanguageTag().lowercase().replace('_', '-')
            if (tag.isBlank() || tag == "und") continue
            AppLanguage.entries.firstOrNull { it.code.lowercase() == tag }?.let { return it }
            val parts = tag.split("-")
            val lang = parts.first()
            when (lang) {
                "zh" -> {
                    val hant = parts.contains("hant")
                    val hans = parts.contains("hans")
                    if (hant || (!hans && parts.any { it == "tw" || it == "hk" || it == "mo" })) {
                        return AppLanguage.ZH_TW
                    }
                    return AppLanguage.ZH
                }
                "en" -> return if (parts.any { it == "gb" || it == "uk" }) AppLanguage.EN_GB else AppLanguage.EN
                "fr" -> return if (parts.contains("ca")) AppLanguage.FR_CA else AppLanguage.FR
                "pt" -> return if (parts.contains("pt")) AppLanguage.PT_PT else AppLanguage.PT_BR
                "sr" -> return if (parts.contains("latn")) AppLanguage.SR_LATN else AppLanguage.SR_CYRL
                "no", "nb" -> return AppLanguage.NB
                "in" -> return AppLanguage.ID
                "iw" -> return AppLanguage.HE
                "fil" -> return AppLanguage.FIL
            }
            AppLanguage.entries.firstOrNull { it.code.substringBefore("-").lowercase() == lang }?.let { return it }
        }
        return AppLanguage.EN
    }

    fun set(context: Context, lang: AppLanguage) {
        loadExtra(context)
        language = lang
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, lang.code).apply()
    }

    /** 清除用户选择的语言，回到跟随系统语言。 */
    fun reset(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        init(context)
    }

    /** 非中文界面下用系统内置的英文货币名，避免卡片里残留中文 */
    fun currencyName(code: String, chineseFallback: String): String {
        if (language == AppLanguage.ZH) return chineseFallback
        if (language == AppLanguage.ZH_TW) return toTraditional(chineseFallback)
        return runCatching {
            java.util.Currency.getInstance(code).getDisplayName(language.locale)
        }.getOrNull() ?: code
    }

    /** 底栏空间只有一格，长语言名取核心词，避免被截断 */
    /** 条目数量搭配，英文按单复数显示，避免出现 “1 entries”。 */
    fun countUnit(count: Int, unitKey: String): String {
        val unit = tr(unitKey)
        return if (language == AppLanguage.EN || language == AppLanguage.EN_GB) {
            val singular = when (unitKey) {
                "笔" -> "entry"; "笔明细" -> "detail"; "天" -> "day"; else -> unit.removeSuffix("s")
            }
            "$count ${if (count == 1) singular else unit}"
        } else {
            "$count $unit"
        }
    }

    /** 汇总入口用：英文 “6 expense entries”，其他语言 “6 笔 支出”。 */
    fun entryPhrase(count: Int, modeChinese: String): String {
        val mode = tr(modeChinese)
        return if (language == AppLanguage.EN || language == AppLanguage.EN_GB) {
            val entry = if (count == 1) "entry" else "entries"
            "$count ${mode.lowercase()} $entry"
        } else {
            "${tr("共")} ${countUnit(count, "笔")} $mode"
        }
    }

    fun navLabel(text: String): String {
        val full = tr(text)
        if (language == AppLanguage.ZH || language == AppLanguage.ZH_TW) return full
        return when (language) {
            AppLanguage.TH -> when (text) {
                "账单" -> "บิล"; "记账" -> "บันทึก"; "统计" -> "สถิติ"; "汇率" -> "แลกเปลี่ยน"; "我的" -> "ฉัน"
                else -> full
            }
            AppLanguage.JA -> when (text) {
                "汇率" -> "為替"; "统计" -> "統計"; "我的" -> "マイ"; else -> full
            }
            AppLanguage.KO, AppLanguage.KO_KP -> when (text) {
                "汇率" -> "환율"; "统计" -> "통계"; "我的" -> "내 정보"; else -> full
            }
            AppLanguage.EN, AppLanguage.EN_GB -> when (text) {
                "账单" -> "Transactions"; "统计" -> "Stats"; "汇率" -> "Rates"; "我的" -> "Profile"; else -> full
            }
            AppLanguage.ES -> when (text) {
                "汇率" -> "Cambio"; "我的" -> "Cuenta"; else -> full
            }
            AppLanguage.DE -> when (text) {
                "账单" -> "Umsätze"; "统计" -> "Statistik"; "汇率" -> "Kurse"; "我的" -> "Profil"; else -> full
            }
            AppLanguage.FR, AppLanguage.FR_CA -> when (text) {
                "账单" -> "Opérations"; "统计" -> "Stats"; "汇率" -> "Taux"; "我的" -> "Profil"; else -> full
            }
            AppLanguage.RU -> when (text) {
                "账单" -> "Операции"; "统计" -> "Статистика"; "汇率" -> "Курсы"; "我的" -> "Профиль"; else -> full
            }
            AppLanguage.PT_BR, AppLanguage.PT_PT -> when (text) {
                "账单" -> "Extrato"; "统计" -> "Estatísticas"; "汇率" -> "Câmbio"; "我的" -> "Perfil"; else -> full
            }
            AppLanguage.IT -> when (text) {
                "账单" -> "Movimenti"; "统计" -> "Statistiche"; "汇率" -> "Cambio"; "我的" -> "Profilo"; else -> full
            }
            else -> full.substringBefore(" ").take(13)
        }
    }

    fun tr(text: String): String {
        if (language == AppLanguage.ZH || text.isBlank()) return text
        if (language == AppLanguage.ZH_TW) return toTraditional(text)
        val lang = language
        val baseColumn = when (lang) {
            AppLanguage.EN, AppLanguage.EN_GB -> 0
            AppLanguage.JA -> 1
            AppLanguage.KO, AppLanguage.KO_KP -> 2
            AppLanguage.ES -> 3
            AppLanguage.FR, AppLanguage.FR_CA -> 4
            AppLanguage.DE -> 5
            AppLanguage.RU -> 6
            else -> -1
        }
        if (baseColumn >= 0) {
            TRANS[text]?.getOrNull(baseColumn)?.let { return localizeDates(it, lang) }
        }
        val exact = translated(lang, text)
        if (exact != null) return localizeDates(exact, lang)
        var out = localizeDates(text, lang)
        for ((src, versions) in ordered) {
            if (src.length < 2) continue
            val dst = if (baseColumn >= 0) versions.getOrNull(baseColumn) else translated(lang, src)
            if (dst.isNullOrBlank()) continue
            if (out.contains(src)) out = out.replace(src, dst)
        }
        return out
    }

    private val ordered = TRANS.entries.sortedByDescending { it.key.length }

    private val monthShort = mapOf(
        AppLanguage.EN to listOf("Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"),
        AppLanguage.JA to listOf("1月","2月","3月","4月","5月","6月","7月","8月","9月","10月","11月","12月"),
        AppLanguage.KO to listOf("1월","2월","3월","4월","5월","6월","7월","8월","9월","10월","11월","12월"),
        AppLanguage.ES to listOf("ene","feb","mar","abr","may","jun","jul","ago","sep","oct","nov","dic"),
        AppLanguage.FR to listOf("janv.","févr.","mars","avr.","mai","juin","juil.","août","sept.","oct.","nov.","déc."),
        AppLanguage.DE to listOf("Jan.","Feb.","März","Apr.","Mai","Juni","Juli","Aug.","Sept.","Okt.","Nov.","Dez."),
        AppLanguage.RU to listOf("янв.","февр.","мар.","апр.","мая","июн.","июл.","авг.","сент.","окт.","нояб.","дек.")
    )

    private val monthFull = mapOf(
        AppLanguage.EN to listOf("January","February","March","April","May","June","July","August","September","October","November","December"),
        AppLanguage.ES to listOf("enero","febrero","marzo","abril","mayo","junio","julio","agosto","septiembre","octubre","noviembre","diciembre"),
        AppLanguage.FR to listOf("janvier","février","mars","avril","mai","juin","juillet","août","septembre","octobre","novembre","décembre"),
        AppLanguage.DE to listOf("Januar","Februar","März","April","Mai","Juni","Juli","August","September","Oktober","November","Dezember"),
        AppLanguage.RU to listOf("января","февраля","марта","апреля","мая","июня","июля","августа","сентября","октября","ноября","декабря")
    )

    private fun localizeDates(input: String, lang: AppLanguage): String {
        fun monthName(m: Int, full: Boolean): String {
            if (m !in 1..12) return "$m"
            if (lang == AppLanguage.JA) return "${m}月"
            if (lang == AppLanguage.KO) return "${m}월"
            val known = (if (full) monthFull[lang] else monthShort[lang])?.getOrNull(m - 1)
            if (known != null) return known
            val cal = java.util.Calendar.getInstance(lang.locale).apply { set(2000, m - 1, 1) }
            return runCatching {
                java.text.SimpleDateFormat(if (full) "MMMM" else "MMM", lang.locale).format(cal.time)
            }.getOrDefault("$m")
        }
        fun westernDate(year: Int, month: Int, day: Int): String? =
            if (lang in listOf(AppLanguage.EN, AppLanguage.EN_GB, AppLanguage.ES, AppLanguage.FR, AppLanguage.FR_CA, AppLanguage.DE, AppLanguage.RU)) {
                val cal = java.util.Calendar.getInstance(lang.locale).apply { set(year, month - 1, day) }
                runCatching {
                    java.text.SimpleDateFormat("MMM d, yyyy", lang.locale).format(cal.time)
                }.getOrNull()
            } else null
        fun localizedDate(month: Int, day: Int): String? =
            runCatching {
                val cal = java.util.Calendar.getInstance(lang.locale).apply { set(2000, month - 1, day) }
                java.text.SimpleDateFormat("d MMM", lang.locale).format(cal.time)
            }.getOrNull()
        var out = input
        out = Regex("(\\d{4})年(\\d{1,2})月(\\d{1,2})日").replace(out) { m ->
            val year = m.groupValues[1].toInt()
            val mo = m.groupValues[2].toInt()
            val day = m.groupValues[3].toInt()
            westernDate(year, mo, day) ?: localizedDate(mo, day)?.let { "$it, $year" } ?: "$year-${"%02d".format(mo)}-${"%02d".format(day)}"
        }
        out = Regex("(\\d{4})年(\\d{1,2})月").replace(out) { m ->
            val year = m.groupValues[1].toInt()
            val mo = m.groupValues[2].toInt()
            when (lang) {
                AppLanguage.JA -> "${year}年${mo}月"
                AppLanguage.KO -> "${year}년 ${mo}월"
                else -> "${monthName(mo, true)} $year"
            }
        }
        out = Regex("(\\d{4})年(?!\\d)").replace(out) { m -> m.groupValues[1] }
        out = Regex("(\\d{1,2})月(\\d{1,2})日").replace(out) { m ->
            val mo = m.groupValues[1].toInt()
            val day = m.groupValues[2].toInt()
            when {
                lang == AppLanguage.JA -> "${mo}月${day}日"
                lang == AppLanguage.KO -> "${mo}월 ${day}일"
                lang == AppLanguage.DE -> "$day. ${monthName(mo, false)}"
                lang == AppLanguage.RU -> "$day ${monthName(mo, false)}"
                else -> localizedDate(mo, day) ?: "$mo/$day"
            }
        }
        out = Regex("(\\d{1,2})月(?!\\d)").replace(out) { m ->
            val mo = m.groupValues[1].toInt()
            when (lang) {
                AppLanguage.JA -> "${mo}月"
                AppLanguage.KO -> "${mo}월"
                else -> monthName(mo, true)
            }
        }
        return out
    }
}
