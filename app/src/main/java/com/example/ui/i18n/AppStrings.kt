package com.example.ui.i18n

object AppStrings {

    // --- BOTTOM NAVIGATION ---
    fun navItems(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "आइटम सूची"
        AppLanguage.SPANISH -> "Artículos"
        AppLanguage.CHINESE -> "商品列表"
        AppLanguage.RUSSIAN -> "Товары"
        else -> "Items"
    }

    fun navCustomers(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "ग्राहक खाता"
        AppLanguage.SPANISH -> "Clientes"
        AppLanguage.CHINESE -> "客户账本"
        AppLanguage.RUSSIAN -> "Клиенты"
        else -> "Customers"
    }

    fun navInvoices(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "रसीदें"
        AppLanguage.SPANISH -> "Facturas"
        AppLanguage.CHINESE -> "收据账单"
        AppLanguage.RUSSIAN -> "Счета"
        else -> "Invoices"
    }

    fun navSettings(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "सेटिंग्स"
        AppLanguage.SPANISH -> "Ajustes"
        AppLanguage.CHINESE -> "设置"
        AppLanguage.RUSSIAN -> "Настройки"
        else -> "Settings"
    }

    // --- COMMON BUTTONS & ACTIONS ---
    fun save(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "सुरक्षित करें"
        AppLanguage.SPANISH -> "Guardar"
        AppLanguage.CHINESE -> "保存"
        AppLanguage.RUSSIAN -> "Сохранить"
        else -> "Save"
    }

    fun cancel(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "रद्द करें"
        AppLanguage.SPANISH -> "Cancelar"
        AppLanguage.CHINESE -> "取消"
        AppLanguage.RUSSIAN -> "Отмена"
        else -> "Cancel"
    }

    fun delete(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "हटाएं"
        AppLanguage.SPANISH -> "Eliminar"
        AppLanguage.CHINESE -> "删除"
        AppLanguage.RUSSIAN -> "Удалить"
        else -> "Delete"
    }

    fun deleteAll(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "सभी हटाएं"
        AppLanguage.SPANISH -> "Eliminar todo"
        AppLanguage.CHINESE -> "全部清空"
        AppLanguage.RUSSIAN -> "Удалить всё"
        else -> "Delete All"
    }

    fun restore(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "पुनर्स्थापित करें"
        AppLanguage.SPANISH -> "Restaurar"
        AppLanguage.CHINESE -> "恢复"
        AppLanguage.RUSSIAN -> "Восстановить"
        else -> "Restore"
    }

    fun done(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "पूर्ण"
        AppLanguage.SPANISH -> "Listo"
        AppLanguage.CHINESE -> "完成"
        AppLanguage.RUSSIAN -> "Готово"
        else -> "Done"
    }

    fun close(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "बंद करें"
        AppLanguage.SPANISH -> "Cerrar"
        AppLanguage.CHINESE -> "关闭"
        AppLanguage.RUSSIAN -> "Закрыть"
        else -> "Close"
    }

    fun edit(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "संपादित करें"
        AppLanguage.SPANISH -> "Editar"
        AppLanguage.CHINESE -> "编辑"
        AppLanguage.RUSSIAN -> "Изменить"
        else -> "Edit"
    }

    fun add(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "जोड़ें"
        AppLanguage.SPANISH -> "Añadir"
        AppLanguage.CHINESE -> "添加"
        AppLanguage.RUSSIAN -> "Добавить"
        else -> "Add"
    }

    fun export(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "निर्यात करें"
        AppLanguage.SPANISH -> "Exportar"
        AppLanguage.CHINESE -> "导出"
        AppLanguage.RUSSIAN -> "Экспорт"
        else -> "Export"
    }

    fun search(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "खोजें..."
        AppLanguage.SPANISH -> "Buscar..."
        AppLanguage.CHINESE -> "搜索..."
        AppLanguage.RUSSIAN -> "Поиск..."
        else -> "Search..."
    }

    // --- QUICK ACTIONS & FAB ---
    fun addSale(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "उधार बिक्री (+)"
        AppLanguage.SPANISH -> "Venta a crédito"
        AppLanguage.CHINESE -> "赊销入账"
        AppLanguage.RUSSIAN -> "Продажа в долг"
        else -> "Sale on credit"
    }

    fun addDeposit(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "भुगतान प्राप्त (-)"
        AppLanguage.SPANISH -> "Pago recibido"
        AppLanguage.CHINESE -> "收到回款"
        AppLanguage.RUSSIAN -> "Получен платёж"
        else -> "Payment received"
    }

    fun saleOnCredit(lang: AppLanguage): String = addSale(lang)

    fun paymentReceived(lang: AppLanguage): String = addDeposit(lang)

    fun addCustomer(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "नया ग्राहक"
        AppLanguage.SPANISH -> "Nuevo Cliente"
        AppLanguage.CHINESE -> "添加客户"
        AppLanguage.RUSSIAN -> "Новый клиент"
        else -> "Add Customer"
    }

    fun addItem(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "नया आइटम"
        AppLanguage.SPANISH -> "Nuevo Artículo"
        AppLanguage.CHINESE -> "添加商品"
        AppLanguage.RUSSIAN -> "Новый товар"
        else -> "Add Item"
    }

    // --- CUSTOMERS & LEDGER SCREEN ---
    fun all(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "सभी"
        AppLanguage.SPANISH -> "TODOS"
        AppLanguage.CHINESE -> "全部"
        AppLanguage.RUSSIAN -> "ВСЕ"
        else -> "ALL"
    }

    fun allCustomers(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "सभी ग्राहक"
        AppLanguage.SPANISH -> "Todos los clientes"
        AppLanguage.CHINESE -> "全部客户"
        AppLanguage.RUSSIAN -> "Все клиенты"
        else -> "All Customers"
    }

    fun suppliers(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "आपूर्तिकर्ता"
        AppLanguage.SPANISH -> "Proveedores"
        AppLanguage.CHINESE -> "供应商"
        AppLanguage.RUSSIAN -> "Поставщики"
        else -> "Suppliers"
    }

    fun dateWise(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "दिनांक अनुसार"
        AppLanguage.SPANISH -> "Por Fecha"
        AppLanguage.CHINESE -> "按日期"
        AppLanguage.RUSSIAN -> "По дате"
        else -> "Date-wise"
    }

    fun youWillGet(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "लेनदारी (Receivable)"
        AppLanguage.SPANISH -> "Por cobrar"
        AppLanguage.CHINESE -> "应收款"
        AppLanguage.RUSSIAN -> "К получению"
        else -> "Receivable"
    }

    fun youWillGive(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "देनदारी (Payable)"
        AppLanguage.SPANISH -> "Por pagar"
        AppLanguage.CHINESE -> "应付款"
        AppLanguage.RUSSIAN -> "К оплате"
        else -> "Payable"
    }

    fun customerDetails(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "ग्राहक विवरण"
        AppLanguage.SPANISH -> "Detalles del Cliente"
        AppLanguage.CHINESE -> "客户详情"
        AppLanguage.RUSSIAN -> "Детали клиента"
        else -> "Customer Details"
    }

    fun balance(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "बकाया राशि"
        AppLanguage.SPANISH -> "Saldo pendiente"
        AppLanguage.CHINESE -> "结余"
        AppLanguage.RUSSIAN -> "Баланс"
        else -> "Balance"
    }

    // --- DATES ---
    fun today(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "आज"
        AppLanguage.SPANISH -> "Hoy"
        AppLanguage.CHINESE -> "今天"
        AppLanguage.RUSSIAN -> "Сегодня"
        else -> "Today"
    }

    fun yesterday(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "कल"
        AppLanguage.SPANISH -> "Ayer"
        AppLanguage.CHINESE -> "昨天"
        AppLanguage.RUSSIAN -> "Вчера"
        else -> "Yesterday"
    }

    // --- SETTINGS CIRCULAR ACTIONS & SECTIONS ---
    fun historyAndData(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "इतिहास एवं डेटा"
        AppLanguage.SPANISH -> "Historial y Datos"
        AppLanguage.CHINESE -> "历史与数据"
        AppLanguage.RUSSIAN -> "История и Данные"
        else -> "History & Data"
    }

    fun security(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "सुरक्षा"
        AppLanguage.SPANISH -> "Seguridad"
        AppLanguage.CHINESE -> "安全"
        AppLanguage.RUSSIAN -> "Безопасность"
        else -> "Security"
    }

    fun preferencesAndLocalization(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "पसंद एवं भाषा"
        AppLanguage.SPANISH -> "Preferencias e Idioma"
        AppLanguage.CHINESE -> "偏好与本地化"
        AppLanguage.RUSSIAN -> "Настройки и Язык"
        else -> "Preferences & Localization"
    }

    fun reminders(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "याद दिलाने वाले संदेश"
        AppLanguage.SPANISH -> "Recordatorios"
        AppLanguage.CHINESE -> "提醒设置"
        AppLanguage.RUSSIAN -> "Напоминания"
        else -> "Reminders"
    }

    // 8 Circular Action Buttons
    fun actionTrash(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "हटाए गए बिल\n(Trash)"
        AppLanguage.SPANISH -> "Recibos\nBorrados"
        AppLanguage.CHINESE -> "已删账单\n回收站"
        AppLanguage.RUSSIAN -> "Корзина\nсчетов"
        else -> "Receipt\nTrash"
    }

    fun actionExport(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "खाता डेटा\nनिर्यात"
        AppLanguage.SPANISH -> "Exportar\nSaldos"
        AppLanguage.CHINESE -> "导出客户\n欠款数据"
        AppLanguage.RUSSIAN -> "Экспорт\nбаланса"
        else -> "Export\nLedger"
    }

    fun actionSync(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "क्लाउड\nसिंक"
        AppLanguage.SPANISH -> "Sincro\nNube"
        AppLanguage.CHINESE -> "自动\n同步"
        AppLanguage.RUSSIAN -> "Авто\nсинхронизация"
        else -> "Auto-Sync\nFrequency"
    }

    fun actionPasscode(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "पासकोड\nसुरक्षा"
        AppLanguage.SPANISH -> "Bloqueo\nPIN"
        AppLanguage.CHINESE -> "应用\n锁码"
        AppLanguage.RUSSIAN -> "ПИН-код\nзащита"
        else -> "Passcode\nLock"
    }

    fun actionLanguage(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "भाषा चयन\n(Language)"
        AppLanguage.SPANISH -> "Idioma\n(Language)"
        AppLanguage.CHINESE -> "语言设置\nLanguage"
        AppLanguage.RUSSIAN -> "Язык\nLanguage"
        else -> "App\nLanguage"
    }

    fun actionUnits(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "नाप-तौल\nइकाइयाँ"
        AppLanguage.SPANISH -> "Unidades de\nMedida"
        AppLanguage.CHINESE -> "计量\n单位"
        AppLanguage.RUSSIAN -> "Единицы\nизмерения"
        else -> "Manage\nUnits"
    }

    fun actionCategories(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "कैटेगरी और\nहेडर"
        AppLanguage.SPANISH -> "Categorías\ny Pestañas"
        AppLanguage.CHINESE -> "商品分类\n与标签"
        AppLanguage.RUSSIAN -> "Категории\nи фильтры"
        else -> "Categories &\nHeaders"
    }

    fun actionReminder(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "व्हाट्सएप\nसंदेश"
        AppLanguage.SPANISH -> "Mensaje\nWhatsApp"
        AppLanguage.CHINESE -> "WhatsApp\n提醒模板"
        AppLanguage.RUSSIAN -> "WhatsApp\nшаблон"
        else -> "WhatsApp\nReminder"
    }

    // Modal Titles
    fun trashModalTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "हटाए गए बिल और रसीदें"
        AppLanguage.SPANISH -> "Recibos Eliminados"
        AppLanguage.CHINESE -> "已删除收据与账单"
        AppLanguage.RUSSIAN -> "Удаленные счета и чеки"
        else -> "Deleted Receipts Trash"
    }

    fun exportModalTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "ग्राहक बकाया राशि निर्यात करें"
        AppLanguage.SPANISH -> "Exportar Saldos de Clientes"
        AppLanguage.CHINESE -> "导出客户欠款结余"
        AppLanguage.RUSSIAN -> "Экспорт задолженностей клиентов"
        else -> "Export Customer Balances"
    }

    fun unitsModalTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "इकाइयाँ प्रबंधित करें"
        AppLanguage.SPANISH -> "Gestionar Unidades"
        AppLanguage.CHINESE -> "管理计量单位"
        AppLanguage.RUSSIAN -> "Управление единицами"
        else -> "Manage Units"
    }

    fun categoriesModalTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "श्रेणियां और टेबल हेडर"
        AppLanguage.SPANISH -> "Categorías y Encabezados"
        AppLanguage.CHINESE -> "分类与表头管理"
        AppLanguage.RUSSIAN -> "Категории и заголовки"
        else -> "Categories & Table Headers"
    }

    fun reminderModalTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "व्हाट्सएप रिमाइंडर टेम्पलेट"
        AppLanguage.SPANISH -> "Plantilla de Recordatorio"
        AppLanguage.CHINESE -> "WhatsApp 付款提醒模板"
        AppLanguage.RUSSIAN -> "Шаблон напоминания в WhatsApp"
        else -> "WhatsApp Reminder Template"
    }

    // Default WhatsApp reminder messages per language
    fun defaultReminderTemplate(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "नमस्ते {customer_name}, {business_name} की ओर से विनम्र अनुस्मारक कि {date} तक आपका बकाया ₹{amount} शेष है। कृपया यथाशीघ्र भुगतान करें। धन्यवाद!"
        AppLanguage.SPANISH -> "Hola {customer_name}, le recordamos cordialmente que tiene un saldo pendiente de {amount} con {business_name} al {date}. Agradecemos su pronto pago. ¡Muchas gracias!"
        AppLanguage.CHINESE -> "您好 {customer_name}，温馨提醒您在 {business_name} 截至 {date} 尚有未付结余 {amount}。请您方便时尽快结清款项。非常感谢！"
        AppLanguage.RUSSIAN -> "Здравствуйте, {customer_name}! Напоминаем, что по состоянию на {date} задолженность в {business_name} составляет {amount}. Пожалуйста, внесите оплату. Спасибо!"
        else -> "Hi {customer_name}, this is a gentle reminder that you have a pending balance of {amount} with {business_name} as of {date}. Please clear it at your earliest convenience. Thank you!"
    }

    // --- AUTH & LOGIN ---
    fun signInToLedger(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "खाता बुक में साइन इन करें"
        AppLanguage.SPANISH -> "Iniciar sesión en su Libro"
        AppLanguage.CHINESE -> "登录您的云端账本"
        AppLanguage.RUSSIAN -> "Войти в бухгалтерию"
        else -> "Sign in to your ledger"
    }

    fun loginSubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "ग्राहक, बिक्री और उधारी का सहज प्रबंधन करें"
        AppLanguage.SPANISH -> "Gestione clientes, ventas y deudas fácilmente"
        AppLanguage.CHINESE -> "轻松管理客户账目、销售与收据"
        AppLanguage.RUSSIAN -> "Управляйте клиентами, продажами и долгами"
        else -> "Manage customers, sales, and khata seamlessly"
    }

    fun notSignedIn(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "साइन इन नहीं हैं"
        AppLanguage.SPANISH -> "No conectado"
        AppLanguage.CHINESE -> "未登录"
        AppLanguage.RUSSIAN -> "Не авторизован"
        else -> "Not signed in"
    }

    fun checkingSession(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "सत्र जांचा जा रहा है..."
        AppLanguage.SPANISH -> "Comprobando sesión..."
        AppLanguage.CHINESE -> "检查会话中..."
        AppLanguage.RUSSIAN -> "Проверка сессии..."
        else -> "Checking session..."
    }

    fun email(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "ईमेल"
        AppLanguage.SPANISH -> "Correo electrónico"
        AppLanguage.CHINESE -> "电子邮箱"
        AppLanguage.RUSSIAN -> "Эл. почта"
        else -> "Email"
    }

    fun password(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "पासवर्ड"
        AppLanguage.SPANISH -> "Contraseña"
        AppLanguage.CHINESE -> "密码"
        AppLanguage.RUSSIAN -> "Пароль"
        else -> "Password"
    }

    fun signIn(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "लॉगिन करें"
        AppLanguage.SPANISH -> "Iniciar Sesión"
        AppLanguage.CHINESE -> "登录"
        AppLanguage.RUSSIAN -> "Войти"
        else -> "Sign In"
    }

    fun createAccount(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "नया खाता बनाएं"
        AppLanguage.SPANISH -> "Crear Cuenta"
        AppLanguage.CHINESE -> "注册账号"
        AppLanguage.RUSSIAN -> "Создать аккаунт"
        else -> "Create Account"
    }

    fun continueOffline(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "ऑफलाइन मोड में जारी रखें"
        AppLanguage.SPANISH -> "Continuar sin conexión"
        AppLanguage.CHINESE -> "离线继续使用"
        AppLanguage.RUSSIAN -> "Продолжить оффлайн"
        else -> "Continue with Local Storage"
    }

    // --- BUSINESS & RECEIPT DETAILS ---
    fun businessAndReceiptSettings(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "व्यापार एवं रसीद सेटिंग्स"
        AppLanguage.SPANISH -> "Ajustes de Negocio y Factura"
        AppLanguage.CHINESE -> "商户与收据配置"
        AppLanguage.RUSSIAN -> "Настройки бизнеса и чеков"
        else -> "Business & Receipt Settings"
    }

    fun businessName(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "व्यापार का नाम"
        AppLanguage.SPANISH -> "Nombre del Negocio"
        AppLanguage.CHINESE -> "商铺名称"
        AppLanguage.RUSSIAN -> "Название бизнеса"
        else -> "Business Name"
    }

    fun businessAddress(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "दुकान/व्यापार का पता"
        AppLanguage.SPANISH -> "Dirección del Negocio"
        AppLanguage.CHINESE -> "营业地址"
        AppLanguage.RUSSIAN -> "Адрес компании"
        else -> "Business Address"
    }

    fun contactNumber(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "सम्पर्क नंबर"
        AppLanguage.SPANISH -> "Teléfono de Contacto"
        AppLanguage.CHINESE -> "联系电话"
        AppLanguage.RUSSIAN -> "Контактный телефон"
        else -> "Contact Number"
    }

    fun upiId(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "UPI आईडी (QR कोड हेतु)"
        AppLanguage.SPANISH -> "ID de UPI (para código QR)"
        AppLanguage.CHINESE -> "UPI 支付账号 (QR 码)"
        AppLanguage.RUSSIAN -> "UPI ID (для QR-кода)"
        else -> "UPI ID (for QR Code)"
    }

    fun saveChanges(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "बदलाव सुरक्षित करें"
        AppLanguage.SPANISH -> "Guardar Cambios"
        AppLanguage.CHINESE -> "保存修改"
        AppLanguage.RUSSIAN -> "Сохранить изменения"
        else -> "Save Changes"
    }

    // --- SECURITY & PASSCODE ---
    fun requirePasscodeStartup(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "शुरुआत में पासकोड की आवश्यकता"
        AppLanguage.SPANISH -> "Requerir PIN al iniciar"
        AppLanguage.CHINESE -> "启动时要求锁屏密码"
        AppLanguage.RUSSIAN -> "Запрашивать PIN при входе"
        else -> "Require Passcode on Startup"
    }

    fun pinLockActive(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "पिन लॉक सक्रिय है"
        AppLanguage.SPANISH -> "Bloqueo por PIN activo"
        AppLanguage.CHINESE -> "PIN 锁已启用"
        AppLanguage.RUSSIAN -> "PIN-код активен"
        else -> "PIN lock active"
    }

    fun requirePinToOpen(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "ऐप खोलने के लिए 4 अंकों का पिन आवश्यक"
        AppLanguage.SPANISH -> "Requiere PIN de 4 dígitos para abrir"
        AppLanguage.CHINESE -> "需输入 4 位数字 PIN 解锁"
        AppLanguage.RUSSIAN -> "Требуется 4-значный PIN для входа"
        else -> "Require 4-digit PIN to open LedgerMate"
    }

    fun changePin(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "4 अंकों का पिन बदलें:"
        AppLanguage.SPANISH -> "Cambiar PIN de 4 dígitos:"
        AppLanguage.CHINESE -> "更改 4 位 PIN 码:"
        AppLanguage.RUSSIAN -> "Изменить 4-значный PIN:"
        else -> "Change 4-Digit PIN:"
    }

    fun enterPin(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "4 अंकों का पिन दर्ज करें:"
        AppLanguage.SPANISH -> "Introduzca PIN de 4 dígitos:"
        AppLanguage.CHINESE -> "输入 4 位 PIN 码:"
        AppLanguage.RUSSIAN -> "Введите 4-значный PIN:"
        else -> "Enter 4-Digit PIN:"
    }

    fun biometricUnlock(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "बायोमेट्रिक अनलॉक"
        AppLanguage.SPANISH -> "Desbloqueo Biométrico"
        AppLanguage.CHINESE -> "生物识别解锁"
        AppLanguage.RUSSIAN -> "Биометрическая разблокировка"
        else -> "Biometric Unlock"
    }

    // --- MODAL DIALOG BODIES ---
    fun autoSyncFrequencyDesc(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "चुनें कि लेजरमेट स्थानीय रिकॉर्ड को क्लाउड से कितनी बार सिंक करे।"
        AppLanguage.SPANISH -> "Elija con qué frecuencia sincronizar los registros con la nube."
        AppLanguage.CHINESE -> "选择云端备份的自动同步频率。"
        AppLanguage.RUSSIAN -> "Выберите частоту синхронизации записей с облаком."
        else -> "Choose how frequently LedgerMate synchronizes local records with cloud backup."
    }

    fun exportLedgerDesc(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "ग्राहक बकाया राशि (नाम, फोन, कुल बकाया) को CSV में निर्यात करें।"
        AppLanguage.SPANISH -> "Exportar saldos pendientes de clientes a archivo CSV estándar."
        AppLanguage.CHINESE -> "导出包含客户姓名、电话及总欠款的标准化 CSV 报表。"
        AppLanguage.RUSSIAN -> "Экспорт задолженностей (имя, телефон, баланс) в CSV файл."
        else -> "Export customer pending balances (Customer Name, Phone, Total Pending Amount) to a standardized CSV."
    }

    fun totalCustomers(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "कुल ग्राहक:"
        AppLanguage.SPANISH -> "Total Clientes:"
        AppLanguage.CHINESE -> "客户总数:"
        AppLanguage.RUSSIAN -> "Всего клиентов:"
        else -> "Total Customers:"
    }

    fun customersWithDues(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "उधारी वाले ग्राहक:"
        AppLanguage.SPANISH -> "Clientes con Deuda:"
        AppLanguage.CHINESE -> "有未结清账款客户:"
        AppLanguage.RUSSIAN -> "Клиенты с долгами:"
        else -> "Customers with Dues:"
    }

    fun totalOutstanding(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "कुल बकाया राशि:"
        AppLanguage.SPANISH -> "Saldo Total Pendiente:"
        AppLanguage.CHINESE -> "总待结欠款:"
        AppLanguage.RUSSIAN -> "Общий долг:"
        else -> "Total Outstanding:"
    }

    fun exportAndShareCsv(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "CSV निर्यात और साझा करें"
        AppLanguage.SPANISH -> "Exportar y Compartir CSV"
        AppLanguage.CHINESE -> "导出并分享 CSV"
        AppLanguage.RUSSIAN -> "Экспорт и отправка CSV"
        else -> "Export & Share CSV"
    }

    fun noDeletedReceipts(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "कोई हटाई गई रसीद नहीं है"
        AppLanguage.SPANISH -> "No hay recibos eliminados"
        AppLanguage.CHINESE -> "回收站中暂无已删除收据"
        AppLanguage.RUSSIAN -> "Нет удаленных чеков"
        else -> "No deleted receipts"
    }

    fun unitsDesc(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "हैंडल (≡) को खींचकर इकाइयों का क्रम बदलें।"
        AppLanguage.SPANISH -> "Arrastre el icono (≡) para reordenar las unidades."
        AppLanguage.CHINESE -> "按住拖动图标 (≡) 调整单位排序。"
        AppLanguage.RUSSIAN -> "Перетаскивайте (≡) для изменения порядка единиц."
        else -> "Drag handle (≡) to reorder units across rate items and bills."
    }

    fun categoriesDesc(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "आइकन पर टैप कर प्रतीक बदलें, (≡) से क्रम बदलें, या नाम संपादित करें।"
        AppLanguage.SPANISH -> "Toque el icono para cambiarlo, arrastre (≡) para reordenar o edite el nombre."
        AppLanguage.CHINESE -> "轻触图标修改矢量图，拖动 (≡) 排序，或重命名分类。"
        AppLanguage.RUSSIAN -> "Нажмите на иконку для смены, перетащите (≡) для сортировки."
        else -> "Tap icon to change vector, drag (≡) to reorder, or edit names."
    }

    // --- PINNED ITEMS SECTION ---
    fun pinned(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "पिन किए गए"
        AppLanguage.SPANISH -> "Fijados"
        AppLanguage.CHINESE -> "已置顶"
        AppLanguage.RUSSIAN -> "Закрепленные"
        else -> "Pinned"
    }

    fun pin(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "पिन करें"
        AppLanguage.SPANISH -> "Fijar"
        AppLanguage.CHINESE -> "置顶"
        AppLanguage.RUSSIAN -> "Закрепить"
        else -> "Pin"
    }

    fun unpin(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "अनपिन करें"
        AppLanguage.SPANISH -> "Desfijar"
        AppLanguage.CHINESE -> "取消置顶"
        AppLanguage.RUSSIAN -> "Открепить"
        else -> "Unpin"
    }

    fun reorder(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "क्रम बदलें"
        AppLanguage.SPANISH -> "Reordenar"
        AppLanguage.CHINESE -> "调整顺序"
        AppLanguage.RUSSIAN -> "Изменить порядок"
        else -> "Reorder"
    }

    fun unpinAll(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "सभी अनपिन करें"
        AppLanguage.SPANISH -> "Desfijar todo"
        AppLanguage.CHINESE -> "全部取消置顶"
        AppLanguage.RUSSIAN -> "Открепить все"
        else -> "Unpin all"
    }

    fun collapse(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "संक्षिप्त करें"
        AppLanguage.SPANISH -> "Contraer"
        AppLanguage.CHINESE -> "收起"
        AppLanguage.RUSSIAN -> "Свернуть"
        else -> "Collapse"
    }

    fun expand(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "विस्तार करें"
        AppLanguage.SPANISH -> "Expandir"
        AppLanguage.CHINESE -> "展开"
        AppLanguage.RUSSIAN -> "Развернуть"
        else -> "Expand"
    }

    fun showMore(lang: AppLanguage, hiddenCount: Int = 0): String = when (lang) {
        AppLanguage.HINDI -> if (hiddenCount > 0) "और दिखाएं ($hiddenCount)" else "और दिखाएं"
        AppLanguage.SPANISH -> if (hiddenCount > 0) "Mostrar más ($hiddenCount)" else "Mostrar más"
        AppLanguage.CHINESE -> if (hiddenCount > 0) "显示更多 ($hiddenCount)" else "显示更多"
        AppLanguage.RUSSIAN -> if (hiddenCount > 0) "Показать ещё ($hiddenCount)" else "Показать ещё"
        else -> if (hiddenCount > 0) "Show more ($hiddenCount)" else "Show more"
    }

    fun showLess(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "कम दिखाएं"
        AppLanguage.SPANISH -> "Mostrar menos"
        AppLanguage.CHINESE -> "收起部分"
        AppLanguage.RUSSIAN -> "Показать меньше"
        else -> "Show less"
    }

    fun undo(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "पूर्ववत करें"
        AppLanguage.SPANISH -> "Deshacer"
        AppLanguage.CHINESE -> "撤销"
        AppLanguage.RUSSIAN -> "Отменить"
        else -> "Undo"
    }

    fun itemsPinnedMessage(count: Int, lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "$count आइटम पिन किए गए"
        AppLanguage.SPANISH -> if (count == 1) "1 artículo fijado" else "$count artículos fijados"
        AppLanguage.CHINESE -> "已置顶 $count 项商品"
        AppLanguage.RUSSIAN -> "$count закрепл."
        else -> if (count == 1) "1 item pinned" else "$count items pinned"
    }

    fun itemsUnpinnedMessage(count: Int, lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "$count आइटम अनपिन किए गए"
        AppLanguage.SPANISH -> if (count == 1) "1 artículo desfijado" else "$count artículos desfijados"
        AppLanguage.CHINESE -> "已取消置顶 $count 项商品"
        AppLanguage.RUSSIAN -> "$count открепл."
        else -> if (count == 1) "1 item unpinned" else "$count items unpinned"
    }

    // --- NOTES FEATURE ---
    fun notes(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "नोट्स"
        AppLanguage.SPANISH -> "Notas"
        AppLanguage.CHINESE -> "备忘录"
        AppLanguage.RUSSIAN -> "Заметки"
        else -> "Notes"
    }

    fun newNote(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "नया नोट"
        AppLanguage.SPANISH -> "Nueva nota"
        AppLanguage.CHINESE -> "新建备忘录"
        AppLanguage.RUSSIAN -> "Новая заметка"
        else -> "New note"
    }

    fun searchNotes(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "नोट्स और सूचियां खोजें..."
        AppLanguage.SPANISH -> "Buscar en notas..."
        AppLanguage.CHINESE -> "搜索标题或内容..."
        AppLanguage.RUSSIAN -> "Поиск заметок..."
        else -> "Search notes..."
    }

    fun labelPurchaseList(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "खरीद सूची"
        AppLanguage.SPANISH -> "Lista de compras"
        AppLanguage.CHINESE -> "采购清单"
        AppLanguage.RUSSIAN -> "Список покупок"
        else -> "Purchase List"
    }

    fun labelCustomers(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "ग्राहक"
        AppLanguage.SPANISH -> "Clientes"
        AppLanguage.CHINESE -> "客户"
        AppLanguage.RUSSIAN -> "Клиенты"
        else -> "Customers"
    }

    fun labelImportantDates(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "महत्वपूर्ण तिथियां"
        AppLanguage.SPANISH -> "Fechas importantes"
        AppLanguage.CHINESE -> "重要日期"
        AppLanguage.RUSSIAN -> "Важные даты"
        else -> "Important Dates"
    }

    fun labelToRemember(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "याद रखने योग्य"
        AppLanguage.SPANISH -> "Para recordar"
        AppLanguage.CHINESE -> "待记事项"
        AppLanguage.RUSSIAN -> "На память"
        else -> "To Remember"
    }

    fun labelGeneral(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "सामान्य"
        AppLanguage.SPANISH -> "General"
        AppLanguage.CHINESE -> "常规"
        AppLanguage.RUSSIAN -> "Общее"
        else -> "General"
    }

    fun translateNoteLabel(rawLabel: String, lang: AppLanguage): String = when (rawLabel) {
        "ALL" -> all(lang)
        "DONE" -> done(lang)
        "Purchase List" -> labelPurchaseList(lang)
        "Customers" -> labelCustomers(lang)
        "Important Dates" -> labelImportantDates(lang)
        "To Remember" -> labelToRemember(lang)
        "General" -> labelGeneral(lang)
        else -> rawLabel
    }

    fun previous7Days(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "पिछले 7 दिन"
        AppLanguage.SPANISH -> "Últimos 7 días"
        AppLanguage.CHINESE -> "过去 7 天"
        AppLanguage.RUSSIAN -> "Предыдущие 7 дней"
        else -> "Previous 7 Days"
    }

    fun notesEmptyTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "अभी कोई नोट नहीं है"
        AppLanguage.SPANISH -> "Aún no hay notas"
        AppLanguage.CHINESE -> "暂无备忘录"
        AppLanguage.RUSSIAN -> "Заметок пока нет"
        else -> "No notes yet"
    }

    fun notesEmptySubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "खरीद सूची, ग्राहक नोट्स या महत्वपूर्ण तारीखें लिखने के लिए नीचे टैप करें।"
        AppLanguage.SPANISH -> "Guarde listas de compras, notas de clientes o fechas importantes."
        AppLanguage.CHINESE -> "随时记录采购清单、客户备注或重要日期。"
        AppLanguage.RUSSIAN -> "Записывайте списки покупок, заметки о клиентах и важные даты."
        else -> "Keep purchase lists, customer notes, important dates, and things to remember."
    }

    fun editedPrefix(dateStr: String, lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "संपादित $dateStr"
        AppLanguage.SPANISH -> "Editado $dateStr"
        AppLanguage.CHINESE -> "编辑于 $dateStr"
        AppLanguage.RUSSIAN -> "Изменено $dateStr"
        else -> "Edited $dateStr"
    }

    fun checklistProgressText(doneCount: Int, totalCount: Int, lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "$totalCount में से $doneCount पूर्ण"
        AppLanguage.SPANISH -> "$doneCount de $totalCount completados"
        AppLanguage.CHINESE -> "已完成 $doneCount / $totalCount"
        AppLanguage.RUSSIAN -> "$doneCount из $totalCount выполнено"
        else -> "$doneCount of $totalCount done"
    }

    fun completedHeading(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "पूर्ण किए गए"
        AppLanguage.SPANISH -> "Completados"
        AppLanguage.CHINESE -> "已完成"
        AppLanguage.RUSSIAN -> "Завершенные"
        else -> "Completed"
    }

    fun addChecklistItem(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "आइटम जोड़ें..."
        AppLanguage.SPANISH -> "Añadir elemento..."
        AppLanguage.CHINESE -> "添加项目..."
        AppLanguage.RUSSIAN -> "Добавить пункт..."
        else -> "Add item..."
    }

    fun noteTitlePlaceholder(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "शीर्षक"
        AppLanguage.SPANISH -> "Título"
        AppLanguage.CHINESE -> "标题"
        AppLanguage.RUSSIAN -> "Заголовок"
        else -> "Title"
    }

    fun noteBodyPlaceholder(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "नोट लिखना शुरू करें..."
        AppLanguage.SPANISH -> "Empiece a escribir..."
        AppLanguage.CHINESE -> "开始输入内容..."
        AppLanguage.RUSSIAN -> "Начните вводить текст..."
        else -> "Start typing..."
    }

    fun checklist(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "सूची"
        AppLanguage.SPANISH -> "Lista"
        AppLanguage.CHINESE -> "清单"
        AppLanguage.RUSSIAN -> "Список"
        else -> "Checklist"
    }

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "लेबल"
        AppLanguage.SPANISH -> "Etiqueta"
        AppLanguage.CHINESE -> "标签"
        AppLanguage.RUSSIAN -> "Метка"
        else -> "Label"
    }

    fun customer(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "ग्राहक"
        AppLanguage.SPANISH -> "Cliente"
        AppLanguage.CHINESE -> "客户"
        AppLanguage.RUSSIAN -> "Клиент"
        else -> "Customer"
    }

    fun reminder(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "रिमाइंडर"
        AppLanguage.SPANISH -> "Recordatorio"
        AppLanguage.CHINESE -> "提醒"
        AppLanguage.RUSSIAN -> "Напоминание"
        else -> "Reminder"
    }

    fun share(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "साझा करें"
        AppLanguage.SPANISH -> "Compartir"
        AppLanguage.CHINESE -> "分享"
        AppLanguage.RUSSIAN -> "Поделиться"
        else -> "Share"
    }

    fun copyText(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "कॉपी करें"
        AppLanguage.SPANISH -> "Copiar"
        AppLanguage.CHINESE -> "复制"
        AppLanguage.RUSSIAN -> "Копировать"
        else -> "Copy"
    }

    fun copiedToClipboard(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "क्लिपबोर्ड पर कॉपी किया गया"
        AppLanguage.SPANISH -> "Copiado al portapapeles"
        AppLanguage.CHINESE -> "已复制到剪贴板"
        AppLanguage.RUSSIAN -> "Скопировано в буфер обмена"
        else -> "Copied to clipboard"
    }

    fun markAsDone(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "पूर्ण चिह्नित करें"
        AppLanguage.SPANISH -> "Marcar como hecho"
        AppLanguage.CHINESE -> "标记为完成"
        AppLanguage.RUSSIAN -> "Отметить выполненным"
        else -> "Mark as done"
    }

    fun notesDeletedMessage(count: Int, lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> if (count == 1) "नोट हटाया गया" else "$count नोट्स हटाए गए"
        AppLanguage.SPANISH -> if (count == 1) "Nota eliminada" else "$count notas eliminadas"
        AppLanguage.CHINESE -> "已删除 $count 条备忘录"
        AppLanguage.RUSSIAN -> if (count == 1) "Заметка удалена" else "Удалено заметок: $count"
        else -> if (count == 1) "Note deleted" else "$count notes deleted"
    }

    fun newLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "नया लेबल"
        AppLanguage.SPANISH -> "Nueva etiqueta"
        AppLanguage.CHINESE -> "新建标签"
        AppLanguage.RUSSIAN -> "Новая метка"
        else -> "New label"
    }

    fun linkCustomer(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "ग्राहक जोड़ें"
        AppLanguage.SPANISH -> "Vincular cliente"
        AppLanguage.CHINESE -> "关联客户"
        AppLanguage.RUSSIAN -> "Привязать клиента"
        else -> "Link Customer"
    }

    fun unlinkCustomer(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "ग्राहक हटाएं"
        AppLanguage.SPANISH -> "Desvincular cliente"
        AppLanguage.CHINESE -> "取消关联客户"
        AppLanguage.RUSSIAN -> "Отвязать клиента"
        else -> "Unlink Customer"
    }

    fun setReminder(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "रिमाइंडर सेट करें"
        AppLanguage.SPANISH -> "Configurar recordatorio"
        AppLanguage.CHINESE -> "设置提醒"
        AppLanguage.RUSSIAN -> "Установить напоминание"
        else -> "Set Reminder"
    }

    fun clearReminder(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "रिमाइंडर हटाएं"
        AppLanguage.SPANISH -> "Borrar recordatorio"
        AppLanguage.CHINESE -> "清除提醒"
        AppLanguage.RUSSIAN -> "Удалить напоминание"
        else -> "Clear Reminder"
    }

    fun dateLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "तारीख (DD/MM/YYYY)"
        AppLanguage.SPANISH -> "Fecha (DD/MM/YYYY)"
        AppLanguage.CHINESE -> "日期 (DD/MM/YYYY)"
        AppLanguage.RUSSIAN -> "Дата (ДД/ММ/ГГГГ)"
        else -> "Date (DD/MM/YYYY)"
    }

    fun timeLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "समय"
        AppLanguage.SPANISH -> "Hora"
        AppLanguage.CHINESE -> "时间"
        AppLanguage.RUSSIAN -> "Время"
        else -> "Time"
    }

    fun untitledNote(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "बिना शीर्षक नोट"
        AppLanguage.SPANISH -> "Nota sin título"
        AppLanguage.CHINESE -> "无标题备忘录"
        AppLanguage.RUSSIAN -> "Без названия"
        else -> "Untitled Note"
    }

    // --- CUSTOMER SORTING (SINGLE ICON CYCLE) ---
    fun sortRecent(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "हालिया"
        AppLanguage.SPANISH -> "Recientes"
        AppLanguage.CHINESE -> "最近"
        AppLanguage.RUSSIAN -> "Недавние"
        else -> "Recent"
    }

    fun sortHighestDue(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "सबसे ज़्यादा बकाया"
        AppLanguage.SPANISH -> "Mayor deuda"
        AppLanguage.CHINESE -> "最高欠款"
        AppLanguage.RUSSIAN -> "Наибольший долг"
        else -> "Highest Due"
    }

    fun sortOldestDue(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "सबसे पुराना बकाया"
        AppLanguage.SPANISH -> "Deuda más antigua"
        AppLanguage.CHINESE -> "最早欠款"
        AppLanguage.RUSSIAN -> "Самый старый долг"
        else -> "Oldest Due"
    }

    fun sortByArea(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "क्षेत्र के अनुसार"
        AppLanguage.SPANISH -> "Por zona"
        AppLanguage.CHINESE -> "按区域"
        AppLanguage.RUSSIAN -> "По району"
        else -> "By Area"
    }

    fun sortByName(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "नाम के अनुसार"
        AppLanguage.SPANISH -> "Por nombre"
        AppLanguage.CHINESE -> "按名称"
        AppLanguage.RUSSIAN -> "По имени"
        else -> "By Name"
    }

    fun sortedByLabel(sortName: String, lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "क्रम: $sortName"
        AppLanguage.SPANISH -> "Ordenado: $sortName"
        AppLanguage.CHINESE -> "排序：$sortName"
        AppLanguage.RUSSIAN -> "Сортировка: $sortName"
        else -> "Sorted by: $sortName"
    }

    fun sortCustomersActionDesc(sortName: String, lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "ग्राहक क्रम बदलें ($sortName)"
        AppLanguage.SPANISH -> "Cambiar orden de clientes ($sortName)"
        AppLanguage.CHINESE -> "切换客户排序 ($sortName)"
        AppLanguage.RUSSIAN -> "Изменить сортировку ($sortName)"
        else -> "Cycle customer sort ($sortName)"
    }

    // --- COMPACT LEDGER & CLEAR / ARCHIVE ---
    fun compactView(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "संक्षिप्त देखें"
        AppLanguage.SPANISH -> "Vista compacta"
        AppLanguage.CHINESE -> "紧凑视图"
        AppLanguage.RUSSIAN -> "Компактный вид"
        else -> "Compact"
    }

    fun compactLedgerTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "संक्षिप्त खाता और आर्काइव"
        AppLanguage.SPANISH -> "Libro compacto y archivo"
        AppLanguage.CHINESE -> "紧凑账本与归档"
        AppLanguage.RUSSIAN -> "Компактный журнал и архив"
        else -> "Compact Ledger & Archive"
    }

    fun compactLedgerInfo(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "मूल प्रविष्टियां सुरक्षित रहती हैं और बकाया नहीं बदलता।"
        AppLanguage.SPANISH -> "Los registros originales no se borran ni cambian el saldo."
        AppLanguage.CHINESE -> "原始记录保持不变，客户余额不受影响。"
        AppLanguage.RUSSIAN -> "Исходные записи не изменяются, баланс остаётся прежним."
        else -> "Original entries stay untouched and customer balance does not change."
    }

    fun oldEntries30DaysTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "पुरानी प्रविष्टियां (30+ दिन)"
        AppLanguage.SPANISH -> "Registros antiguos (30+ días)"
        AppLanguage.CHINESE -> "30天以上旧记录"
        AppLanguage.RUSSIAN -> "Старые записи (30+ дн.)"
        else -> "Old Entries (30+ days)"
    }

    fun noOldEntries30Days(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "30 दिन से पुरानी कोई सक्रिय प्रविष्टि नहीं है।"
        AppLanguage.SPANISH -> "No hay registros activos de más de 30 días."
        AppLanguage.CHINESE -> "没有超过30天的活跃记录。"
        AppLanguage.RUSSIAN -> "Нет активных записей старше 30 дней."
        else -> "No active entries older than 30 days."
    }

    fun archivedSectionTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "आर्काइव किया गया"
        AppLanguage.SPANISH -> "Archivado"
        AppLanguage.CHINESE -> "已归档"
        AppLanguage.RUSSIAN -> "Архив"
        else -> "Archived"
    }

    fun noArchivedEntries(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "अभी कोई आर्काइव प्रविष्टि नहीं है।"
        AppLanguage.SPANISH -> "Aún no hay registros archivados."
        AppLanguage.CHINESE -> "暂无已归档记录。"
        AppLanguage.RUSSIAN -> "Пока нет архивных записей."
        else -> "No archived history yet."
    }

    fun clearAndStartFresh(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "साफ़ करें और नई शुरुआत करें"
        AppLanguage.SPANISH -> "Limpiar y empezar de nuevo"
        AppLanguage.CHINESE -> "清账并重新开始"
        AppLanguage.RUSSIAN -> "Очистить и начать заново"
        else -> "Clear & start fresh"
    }

    fun clearLedgerBalanceNotZeroMessage(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "नई शुरुआत के लिए पहले भुगतान दर्ज करें ताकि बकाया ₹0 हो जाए।"
        AppLanguage.SPANISH -> "Registra el pago primero para que el saldo sea ₹0."
        AppLanguage.CHINESE -> "请先记录收付款，待余额为 ₹0 后再重新开始。"
        AppLanguage.RUSSIAN -> "Сначала запишите оплату, чтобы баланс стал ₹0."
        else -> "Record payment first so the net balance is ₹0 before clearing."
    }

    fun clearLedgerConfirmTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "खाता साफ़ कर नई शुरुआत करें?"
        AppLanguage.SPANISH -> "¿Limpiar y empezar de nuevo?"
        AppLanguage.CHINESE -> "清账并重新开始？"
        AppLanguage.RUSSIAN -> "Очистить и начать заново?"
        else -> "Clear & start fresh?"
    }

    fun clearLedgerConfirmBody(count: Int, lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "सभी $count सक्रिय प्रविष्टियां आर्काइव इतिहास में सुरक्षित चली जाएंगी (हटाई नहीं जाएंगी) और खाता ₹0 से नया शुरू होगा।"
        AppLanguage.SPANISH -> "Los $count registros activos pasarán al historial archivado de solo lectura (sin borrarse) y el saldo empezará limpio en ₹0."
        AppLanguage.CHINESE -> "全部 $count 条活跃记录将移入只读归档历史（不会删除），当前账本将从 ₹0 重新开始。"
        AppLanguage.RUSSIAN -> "Все $count активных записей будут перенесены в архив (без удаления), а текущий журнал начнётся с ₹0."
        else -> "All $count active entries will move to read-only Archived history (never deleted), leaving an empty ledger at ₹0."
    }

    fun ledgerClearedArchivedMessage(count: Int, lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "$count प्रविष्टियां आर्काइव की गईं — खाता साफ़ है"
        AppLanguage.SPANISH -> "$count registros archivados — cuenta limpia"
        AppLanguage.CHINESE -> "已归档 $count 条记录，账本已清空"
        AppLanguage.RUSSIAN -> "Архивировано записей: $count — журнал очищен"
        else -> "Archived $count entries — ledger cleared"
    }

    fun archivedRestoredMessage(count: Int, lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "$count आर्काइव प्रविष्टियां वापस लाई गईं"
        AppLanguage.SPANISH -> "$count registros restaurados del archivo"
        AppLanguage.CHINESE -> "已从归档恢复 $count 条记录"
        AppLanguage.RUSSIAN -> "Восстановлено из архива: $count"
        else -> "Restored $count archived entries"
    }

    fun noActiveEntriesToClear(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "साफ़ करने के लिए कोई सक्रिय प्रविष्टि नहीं है"
        AppLanguage.SPANISH -> "No hay registros activos para archivar"
        AppLanguage.CHINESE -> "没有可归档的活跃记录"
        AppLanguage.RUSSIAN -> "Нет активных записей для архивации"
        else -> "No active entries to clear"
    }

    fun includeArchivedInPdf(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "PDF में आर्काइव शामिल करें"
        AppLanguage.SPANISH -> "Incluir archivados en el PDF"
        AppLanguage.CHINESE -> "在 PDF 中包含已归档记录"
        AppLanguage.RUSSIAN -> "Включить архив в PDF"
        else -> "Include archived history in PDF"
    }

    fun sharePdfWithArchived(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "आर्काइव सहित PDF शेयर करें"
        AppLanguage.SPANISH -> "Compartir PDF con archivo"
        AppLanguage.CHINESE -> "分享含归档的 PDF"
        AppLanguage.RUSSIAN -> "Поделиться PDF с архивом"
        else -> "Share PDF with Archived"
    }

    fun entriesCountLabel(count: Int, lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "$count प्रविष्टियां"
        AppLanguage.SPANISH -> if (count == 1) "1 registro" else "$count registros"
        AppLanguage.CHINESE -> "$count 条记录"
        AppLanguage.RUSSIAN -> "$count зап."
        else -> if (count == 1) "1 entry" else "$count entries"
    }

    fun hapticFeedback(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "हैप्टिक फीडबैक"
        AppLanguage.SPANISH -> "Respuesta háptica"
        AppLanguage.CHINESE -> "触感反馈"
        AppLanguage.RUSSIAN -> "Тактильный отклик"
        else -> "Haptic feedback"
    }

    fun hapticFeedbackSubtitle(enabled: Boolean, lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> if (enabled) "क्रियाओं पर हल्का कंपन चालू है" else "कंपन बंद है"
        AppLanguage.SPANISH -> if (enabled) "Vibración sutil al realizar acciones" else "Respuesta táctil desactivada"
        AppLanguage.CHINESE -> if (enabled) "操作时提供轻柔触感" else "触感反馈已关闭"
        AppLanguage.RUSSIAN -> if (enabled) "Лёгкая вибрация при действиях" else "Тактильный отклик отключён"
        else -> if (enabled) "Subtle tactile feedback on actions" else "Haptic feedback is off"
    }

    // ---- Step 7: Calm Empty States, Search & Filter Strings ----

    fun noResultsForQuery(query: String, lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "\"$query\" के लिए कोई परिणाम नहीं"
        AppLanguage.SPANISH -> "Sin resultados para \"$query\""
        AppLanguage.CHINESE -> "未找到“$query”的结果"
        AppLanguage.RUSSIAN -> "Нет результатов для «$query»"
        else -> "No results for \"$query\""
    }

    fun noResultsSubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "कोई अलग शब्द खोजकर देखें।"
        AppLanguage.SPANISH -> "Prueba con otro término de búsqueda."
        AppLanguage.CHINESE -> "请尝试其他搜索关键词。"
        AppLanguage.RUSSIAN -> "Попробуйте другой поисковый запрос."
        else -> "Try a different search term."
    }

    fun noMatchesTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "कोई मिलान नहीं"
        AppLanguage.SPANISH -> "Sin coincidencias"
        AppLanguage.CHINESE -> "没有匹配项"
        AppLanguage.RUSSIAN -> "Нет совпадений"
        else -> "No matches"
    }

    fun noMatchesSubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "सक्रिय फ़िल्टर से कोई रिकॉर्ड मेल नहीं खाता।"
        AppLanguage.SPANISH -> "Ningún elemento coincide con tus filtros."
        AppLanguage.CHINESE -> "没有符合当前筛选条件的内容。"
        AppLanguage.RUSSIAN -> "Нет записей, подходящих под фильтры."
        else -> "No items match your active filters."
    }

    fun clearFilters(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "फ़िल्टर साफ़ करें"
        AppLanguage.SPANISH -> "Borrar filtros"
        AppLanguage.CHINESE -> "清除筛选"
        AppLanguage.RUSSIAN -> "Сбросить фильтры"
        else -> "Clear filters"
    }

    fun noCustomersTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "अभी कोई ग्राहक नहीं"
        AppLanguage.SPANISH -> "Sin clientes aún"
        AppLanguage.CHINESE -> "暂无客户"
        AppLanguage.RUSSIAN -> "Пока нет клиентов"
        else -> "No customers yet"
    }

    fun noCustomersSubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "खाता शुरू करने के लिए अपना पहला ग्राहक जोड़ें।"
        AppLanguage.SPANISH -> "Agrega tu primer cliente para registrar saldos."
        AppLanguage.CHINESE -> "添加第一位客户以开始记账。"
        AppLanguage.RUSSIAN -> "Добавьте первого клиента для учёта балансов."
        else -> "Add your first customer to start tracking balances."
    }

    fun addCustomerAction(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "ग्राहक जोड़ें"
        AppLanguage.SPANISH -> "Agregar cliente"
        AppLanguage.CHINESE -> "添加客户"
        AppLanguage.RUSSIAN -> "Добавить клиента"
        else -> "Add customer"
    }

    fun noDateEntriesTitle(dateLabel: String, lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "$dateLabel के लिए कोई प्रविष्टि नहीं"
        AppLanguage.SPANISH -> "Sin registros para $dateLabel"
        AppLanguage.CHINESE -> "$dateLabel 暂无记录"
        AppLanguage.RUSSIAN -> "Нет записей за $dateLabel"
        else -> "No entries for $dateLabel"
    }

    fun noDateEntriesSubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "इस तारीख की बिक्री या भुगतान जोड़ें।"
        AppLanguage.SPANISH -> "Registra una venta o pago para esta fecha."
        AppLanguage.CHINESE -> "为此日期添加一笔销售或收款记录。"
        AppLanguage.RUSSIAN -> "Добавьте продажу или платёж за эту дату."
        else -> "Record a sale or payment for this date."
    }

    fun addEntryForDateAction(dateLabel: String, lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "$dateLabel के लिए जोड़ें"
        AppLanguage.SPANISH -> "Agregar para $dateLabel"
        AppLanguage.CHINESE -> "添加到 $dateLabel"
        AppLanguage.RUSSIAN -> "Добавить за $dateLabel"
        else -> "Add entry for $dateLabel"
    }

    fun noItemsTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "अभी कोई आइटम नहीं"
        AppLanguage.SPANISH -> "Sin artículos aún"
        AppLanguage.CHINESE -> "暂无商品"
        AppLanguage.RUSSIAN -> "Пока нет товаров"
        else -> "No items yet"
    }

    fun noItemsSubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "त्वरित बिलिंग के लिए आइटम और दरें जोड़ें।"
        AppLanguage.SPANISH -> "Agrega artículos y precios para facturar rápido."
        AppLanguage.CHINESE -> "添加商品和价格以便快速开单和查询。"
        AppLanguage.RUSSIAN -> "Добавьте товары и цены для быстрого расчёта."
        else -> "Add items and rates for quick billing and lookup."
    }

    fun addNewItemAction(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "नया आइटम जोड़ें"
        AppLanguage.SPANISH -> "Agregar artículo"
        AppLanguage.CHINESE -> "添加新商品"
        AppLanguage.RUSSIAN -> "Добавить товар"
        else -> "Add new item"
    }

    fun noTransactionsTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "अभी कोई लेन-देन नहीं"
        AppLanguage.SPANISH -> "Sin transacciones aún"
        AppLanguage.CHINESE -> "暂无交易记录"
        AppLanguage.RUSSIAN -> "Пока нет операций"
        else -> "No transactions yet"
    }

    fun noTransactionsSubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "बिक्री या भुगतान दर्ज करने के लिए नीचे टैप करें।"
        AppLanguage.SPANISH -> "Registra una venta o pago para iniciar este libro."
        AppLanguage.CHINESE -> "记录一笔销售或收款以开始此账本。"
        AppLanguage.RUSSIAN -> "Запишите продажу или платёж, чтобы начать учёт."
        else -> "Record a sale or payment to start this ledger."
    }

    fun noInvoicesTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "अभी कोई बिल या रसीद नहीं"
        AppLanguage.SPANISH -> "Sin facturas ni recibos"
        AppLanguage.CHINESE -> "暂无账单或收据"
        AppLanguage.RUSSIAN -> "Пока нет счетов и чеков"
        else -> "No invoices yet"
    }

    fun noInvoicesSubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "पहली रसीद या बिल बनाने के लिए '+' टैप करें।"
        AppLanguage.SPANISH -> "Crea un recibo o factura para comenzar."
        AppLanguage.CHINESE -> "创建一张账单或收据即可开始。"
        AppLanguage.RUSSIAN -> "Создайте счёт или чек, чтобы начать."
        else -> "Create a receipt or invoice to get started."
    }

    fun createInvoiceAction(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "बिल बनाएं"
        AppLanguage.SPANISH -> "Crear factura"
        AppLanguage.CHINESE -> "创建账单"
        AppLanguage.RUSSIAN -> "Создать счёт"
        else -> "Create invoice"
    }

    fun noPriceHistoryTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "अभी कोई मूल्य इतिहास नहीं"
        AppLanguage.SPANISH -> "Sin historial de precios"
        AppLanguage.CHINESE -> "暂无价格记录"
        AppLanguage.RUSSIAN -> "Нет истории цен"
        else -> "No price history yet"
    }

    fun noPriceHistorySubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "दरों में बदलाव देखने के लिए मूल्य जोड़ें।"
        AppLanguage.SPANISH -> "Agrega un precio para seguir sus cambios."
        AppLanguage.CHINESE -> "添加价格记录以跟踪价格变化。"
        AppLanguage.RUSSIAN -> "Добавьте цену, чтобы отслеживать изменения."
        else -> "Add a price point to track rate changes."
    }

    fun trashEmptyTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "ट्रैश खाली है"
        AppLanguage.SPANISH -> "La papelera está vacía"
        AppLanguage.CHINESE -> "回收站为空"
        AppLanguage.RUSSIAN -> "Корзина пуста"
        else -> "Trash is empty"
    }

    fun trashEmptySubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "हटाए गए रिकॉर्ड एक-टैप रिकवरी के लिए यहाँ दिखते हैं।"
        AppLanguage.SPANISH -> "Los registros eliminados aparecen aquí para recuperarlos."
        AppLanguage.CHINESE -> "已删除的记录会保存在这里以便恢复。"
        AppLanguage.RUSSIAN -> "Удалённые записи хранятся здесь для восстановления."
        else -> "Deleted records stay here for one-tap recovery."
    }

    fun noReportDataTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "अभी कोई रिपोर्ट डेटा नहीं"
        AppLanguage.SPANISH -> "Sin datos de reporte aún"
        AppLanguage.CHINESE -> "暂无报表数据"
        AppLanguage.RUSSIAN -> "Пока нет данных отчёта"
        else -> "No report data yet"
    }

    fun noReportDataSubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.HINDI -> "ग्राहक और बिल जोड़ने पर सारांश यहाँ दिखेगा।"
        AppLanguage.SPANISH -> "Los resúmenes aparecerán al agregar actividad."
        AppLanguage.CHINESE -> "添加客户和账单后，汇总将显示在此处。"
        AppLanguage.RUSSIAN -> "Сводки появятся здесь по мере добавления записей."
        else -> "Summaries appear here as you add activity."
    }
}



