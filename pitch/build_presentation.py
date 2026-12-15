# -*- coding: utf-8 -*-
"""Сборка презентации «Универсал Кредит — мобильное приложение».
Тексты и цвета — в блоке НАСТРОЙКИ ниже. Запуск:  pip install python-pptx  ->  python build_presentation.py
Готовый .pptx тоже полностью редактируется в PowerPoint (все тексты — обычные текстовые поля)."""
import os
from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_SHAPE
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR

# ===================== НАСТРОЙКИ =====================
ORANGE, YELLOW, NAVY, DARK, BG, GREY, WHITE = "F07A0C", "F9B21B", "0E3F7E", "1B2434", "F4F7FB", "6B7689", "FFFFFF"
FONT = "Arial"
HERE = os.path.dirname(os.path.abspath(__file__))
SCR = os.path.join(HERE, "screens")          # картинки экранов: 11.png … 74.png
OUT = os.path.join(HERE, "Universal-Kredit-presentation.pptx")
# =====================================================

prs = Presentation(); prs.slide_width, prs.slide_height = Inches(13.333), Inches(7.5)
BLANK = prs.slide_layouts[6]
rgb = lambda h: RGBColor.from_string(h)

def box(s, x, y, w, h, fill=WHITE, shape=MSO_SHAPE.ROUNDED_RECTANGLE, line=None, radius=0.08):
    sh = s.shapes.add_shape(shape, Inches(x), Inches(y), Inches(w), Inches(h))
    sh.fill.solid(); sh.fill.fore_color.rgb = rgb(fill)
    if line: sh.line.color.rgb = rgb(line); sh.line.width = Pt(1)
    else: sh.line.fill.background()
    if shape == MSO_SHAPE.ROUNDED_RECTANGLE: sh.adjustments[0] = radius
    sh.shadow.inherit = False
    return sh

def text(s, x, y, w, h, t, size=16, color=DARK, bold=False, align=PP_ALIGN.LEFT, anchor=MSO_ANCHOR.TOP, spacing=1.1):
    tb = s.shapes.add_textbox(Inches(x), Inches(y), Inches(w), Inches(h)); tf = tb.text_frame
    tf.word_wrap = True; tf.vertical_anchor = anchor
    tf.margin_left = tf.margin_right = tf.margin_top = tf.margin_bottom = 0
    for i, line in enumerate(t.split("\n")):
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        p.alignment = align; p.line_spacing = spacing
        r = p.add_run(); r.text = line
        r.font.size, r.font.bold, r.font.name = Pt(size), bold, FONT; r.font.color.rgb = rgb(color)
    return tb

def phone(s, code, x, y, h=5.2):
    return s.shapes.add_picture(os.path.join(SCR, f"{code}.png"), Inches(x), Inches(y), height=Inches(h))

def slide(title=None, kicker=None, num=None, tw=12):
    s = prs.slides.add_slide(BLANK)
    s.background.fill.solid(); s.background.fill.fore_color.rgb = rgb(BG)
    if title:
        box(s, 0, 0, 0.18, 7.5, ORANGE, MSO_SHAPE.RECTANGLE)
        if kicker: text(s, 0.7, 0.45, 10, 0.4, kicker.upper(), 13, ORANGE, True)
        text(s, 0.7, 0.8, tw, 0.9, title, 32, NAVY, True)
    if num: text(s, 12.3, 7.0, 0.7, 0.3, str(num), 11, GREY, align=PP_ALIGN.RIGHT)
    return s

def card(s, x, y, w, h, head, body, accent=ORANGE, hs=17, bs=13):
    box(s, x, y, w, h, WHITE)
    box(s, x + 0.3, y + 0.3, 0.5, 0.08, accent, MSO_SHAPE.RECTANGLE)
    text(s, x + 0.3, y + 0.5, w - 0.6, 0.7, head, hs, NAVY, True)
    text(s, x + 0.3, y + 1.3, w - 0.6, h - 1.4, body, bs, GREY, spacing=1.2)

# ---------- 1. Обложка ----------
s = prs.slides.add_slide(BLANK)
s.background.fill.solid(); s.background.fill.fore_color.rgb = rgb(ORANGE)
box(s, 7.4, -1.5, 8, 8, YELLOW, MSO_SHAPE.OVAL)
text(s, 0.8, 0.8, 6, 0.4, "КОНЦЕПЦИЯ ПРОЕКТА · 2026", 14, WHITE, True)
text(s, 0.8, 1.5, 6.5, 2.2, "Универсал Кредит\nв смартфоне", 46, WHITE, True, spacing=1.0)
text(s, 0.8, 3.7, 6.2, 1.2, "Мобильное приложение для онлайн-кредитования:\nзаявка, подпись, оплата и поддержка — без визита в филиал", 18, WHITE)
b = box(s, 0.8, 5.5, 3.6, 0.7, NAVY, radius=0.5)
text(s, 0.8, 5.5, 3.6, 0.7, "iOS · Android · Веб-панель", 15, WHITE, True, PP_ALIGN.CENTER, MSO_ANCHOR.MIDDLE)
phone(s, "21", 7.6, 1.2, 5.9); phone(s, "14", 10.2, 0.6, 6.3)

# ---------- 2. Проблема ----------
s = slide("Сегодня займ неудобно получать и обслуживать", "Проблема", 2)
for i, (h, b) in enumerate([
    ("Нужно ехать в филиал", "Для заявки, подписи договора и консультаций клиент тратит время на дорогу и очередь."),
    ("Долгое решение", "Бумажные анкеты и ручная проверка данных растягивают ответ на дни."),
    ("Неудобная оплата", "Нет единого места, где видно график, остаток долга и можно оплатить в пару касаний."),
    ("Клиенты уходят онлайн", "Банки и МФК уже выдают займы в смартфоне — молодая аудитория выбирает их."),
]):
    card(s, 0.7 + i * 3.05, 2.2, 2.85, 3.6, h, b)
text(s, 0.7, 6.2, 12, 0.6, "Итог: компания теряет клиентов и тратит ресурсы филиалов на рутину.", 18, ORANGE, True)

# ---------- 3. Решение ----------
s = slide("Решение: всё о займе —\nв одном приложении", "Решение", 3, tw=7.6)
text(s, 0.7, 2.35, 7.4, 2.0, "Клиент считает займ, подаёт заявку, проходит проверку личности, подписывает договор SMS-кодом и оплачивает — прямо в смартфоне. Сотрудники рассматривают заявки в веб-панели, данные синхронизируются с АБС MFSys.", 17, DARK, spacing=1.3)
for i, (n, l) in enumerate([("≈15 мин", "на онлайн-заявку"), ("24/7", "доступ к займам и оплате"), ("0", "визитов в филиал для повторного займа")]):
    box(s, 0.7 + i * 2.35, 4.4, 2.15, 1.7, WHITE)
    text(s, 0.85 + i * 2.35, 4.55, 1.9, 0.7, n, 30, ORANGE, True)
    text(s, 0.85 + i * 2.35, 5.3, 1.9, 0.7, l, 13, GREY)
text(s, 0.7, 6.4, 7, 0.4, "* целевые показатели, уточняются на пилоте", 11, GREY)
phone(s, "14", 8.6, 1.0, 6.2); phone(s, "44", 10.7, 1.4, 5.6)

# ---------- 4. Путь клиента ----------
s = slide("Заявка за 4 шага", "Ключевые экраны", 4)
for i, (code, cap) in enumerate([("21", "1. Калькулятор"), ("32", "2. Данные клиента"), ("34", "3. Подпись SMS-кодом"), ("42", "4. Статус заявки")]):
    x = 0.9 + i * 3.1
    phone(s, code, x, 1.75, 4.9)
    text(s, x - 0.2, 6.75, 2.75, 0.4, cap, 15, NAVY, True, PP_ALIGN.CENTER)

# ---------- 5. Возможности ----------
s = slide("Возможности приложения", "Функции", 5)
feats = [
    ("Онлайн-заявка", "Анкета, документы и отправка без похода в офис"),
    ("Калькулятор", "Сумма, срок, платёж и график — сразу"),
    ("Мои кредиты", "Остаток, график, история платежей, справки"),
    ("Оплата", "Через почти все платёжные системы КР"),
    ("Товары в кредит", "Покупки у партнёров, в т.ч. OGOGO"),
    ("Подпись SMS-кодом", "Договор подписывается в приложении"),
    ("Проверка личности", "Паспорт + селфи с liveness-проверкой"),
    ("Филиалы и поддержка", "Карта филиалов, чат, звонок, FAQ"),
    ("Веб-панель", "Сотрудники рассматривают заявки онлайн"),
]
for i, (h, b) in enumerate(feats):
    x, y = 0.7 + (i % 3) * 4.05, 1.9 + (i // 3) * 1.75
    box(s, x, y, 3.85, 1.55, WHITE)
    box(s, x + 0.25, y + 0.3, 0.12, 0.95, ORANGE if i % 2 == 0 else YELLOW, MSO_SHAPE.RECTANGLE)
    text(s, x + 0.55, y + 0.25, 3.1, 0.45, h, 17, NAVY, True)
    text(s, x + 0.55, y + 0.72, 3.1, 0.75, b, 13, GREY, spacing=1.15)

# ---------- 6. Кредиты и оплата ----------
s = slide("Обслуживание займа: график, оплата, чек", "Ключевые экраны", 6)
for i, (code, cap) in enumerate([("51", "Мои кредиты"), ("52", "Детали и график"), ("53", "Выбор способа оплаты"), ("54", "Платёж принят")]):
    x = 0.9 + i * 3.1
    phone(s, code, x, 1.75, 4.9)
    text(s, x - 0.2, 6.75, 2.75, 0.4, cap, 15, NAVY, True, PP_ALIGN.CENTER)

# ---------- 7. Проверки и безопасность ----------
s = slide("Проверка клиента и безопасность", "Скоринг и KYC", 7, tw=8)
steps = [("Паспорт + селфи", "Распознавание документа и liveness-проверка"),
         ("Тундук", "Данные ГРС и Соцфонда: личность, доход, стаж"),
         ("Бюро «Ишеним»", "Кредитная история и текущая нагрузка"),
         ("Решение", "Скоринг + сотрудник в веб-панели"),
         ("Подпись SMS", "Договор подписан, деньги выданы")]
for i, (h, b) in enumerate(steps):
    y = 1.85 + i * 1.0
    box(s, 0.7, y, 0.75, 0.75, ORANGE if i < 4 else NAVY, MSO_SHAPE.OVAL)
    text(s, 0.7, y, 0.75, 0.75, str(i + 1), 20, WHITE, True, PP_ALIGN.CENTER, MSO_ANCHOR.MIDDLE)
    text(s, 1.7, y + 0.02, 6.5, 0.4, h, 18, NAVY, True)
    text(s, 1.7, y + 0.4, 6.5, 0.4, b, 14, GREY)
box(s, 0.7, 6.85, 7.3, 0.01, "D5DCE8", MSO_SHAPE.RECTANGLE)
phone(s, "33", 8.9, 1.5, 5.6); phone(s, "13", 10.9, 1.9, 5.2)

# ---------- 8. Архитектура ----------
s = slide("Архитектура и интеграции", "Как это устроено", 8)
def node(x, y, w, h, t, sub, fill, fc=WHITE):
    box(s, x, y, w, h, fill)
    text(s, x, y + 0.18, w, 0.4, t, 16, fc, True, PP_ALIGN.CENTER)
    text(s, x, y + 0.6, w, h - 0.6, sub, 12, fc, align=PP_ALIGN.CENTER)
node(0.7, 2.2, 2.9, 1.4, "Мобильное приложение", "Flutter · iOS и Android", ORANGE)
node(0.7, 4.3, 2.9, 1.4, "Веб-панель сотрудника", "Рассмотрение заявок, отчёты", YELLOW, DARK)
node(4.6, 2.9, 3.2, 2.1, "Backend API", "Spring Boot\nбезопасность, скоринг,\nбизнес-логика", NAVY)
ints = [("АБС MFSys", "договоры, графики, платежи"), ("Тундук", "ГРС, Соцфонд"), ("Бюро «Ишеним»", "кредитная история"),
        ("Платёжные системы", "оплата займов"), ("SMS-шлюз", "коды входа и подписи"), ("Партнёры / OGOGO", "товары в кредит")]
for i, (t, sub) in enumerate(ints):
    x, y = 8.8 + (i % 2) * 2.2, 1.9 + (i // 2) * 1.6
    box(s, x, y, 2.05, 1.4, WHITE, line="D5DCE8")
    text(s, x + 0.1, y + 0.25, 1.85, 0.5, t, 14, NAVY, True, PP_ALIGN.CENTER)
    text(s, x + 0.1, y + 0.75, 1.85, 0.5, sub, 11, GREY, align=PP_ALIGN.CENTER)
for (x1, y1, x2, y2) in [(3.6, 2.9, 4.6, 3.6), (3.6, 5.0, 4.6, 4.3), (7.8, 3.95, 8.8, 3.95)]:
    ln = s.shapes.add_connector(1, Inches(x1), Inches(y1), Inches(x2), Inches(y2)); ln.line.color.rgb = rgb(GREY); ln.line.width = Pt(2)
text(s, 0.7, 6.55, 12, 0.5, "Данные о займах берутся из MFSys — приложение не дублирует учёт, а даёт к нему удобный доступ.", 14, GREY)

# ---------- 9. Дорожная карта ----------
s = slide("Дорожная карта и объём работ", "План", 9)
phases = [("Этап 1 · MVP", "≈ 3–4 мес.", "Вход по SMS и PIN\nКалькулятор и продукты\nОнлайн-заявка и статус\nМои кредиты, график\nОплата займа\nВеб-панель (базовая)", ORANGE),
          ("Этап 2 · Скоринг", "≈ 2–3 мес.", "Паспорт + селфи, liveness\nТундук: ГРС, Соцфонд\nБюро «Ишеним»\nПодпись договора SMS\nАвто-скоринг", YELLOW),
          ("Этап 3 · Рост", "≈ 2–3 мес.", "Товары в кредит / OGOGO\nФилиалы на карте\nЧат поддержки, push\nАналитика и отчёты\nРасширение платёжных систем", NAVY)]
for i, (h, d, b, col) in enumerate(phases):
    x = 0.7 + i * 4.05
    box(s, x, 1.9, 3.85, 0.75, col, radius=0.2)
    text(s, x + 0.3, 1.9, 2.6, 0.75, h, 17, DARK if col == YELLOW else WHITE, True, anchor=MSO_ANCHOR.MIDDLE)
    text(s, x + 2.5, 1.9, 1.15, 0.75, d, 12, DARK if col == YELLOW else WHITE, align=PP_ALIGN.RIGHT, anchor=MSO_ANCHOR.MIDDLE)
    box(s, x, 2.8, 3.85, 2.9, WHITE)
    text(s, x + 0.3, 3.0, 3.3, 2.6, b, 14, DARK, spacing=1.35)
box(s, 0.7, 5.95, 11.95, 1.0, NAVY)
text(s, 1.0, 5.95, 11.4, 1.0, "Объём кода (ориентир):  MVP ≈ 8–12 тыс. строк   ·   полная версия ≈ 25–40 тыс. строк   ·   стек: Flutter + Spring Boot", 14, WHITE, True, anchor=MSO_ANCHOR.MIDDLE)

# ---------- 10. Потенциал ----------
s = slide("Что получает компания", "Потенциал", 10)
gains = [("Новые клиенты", "Онлайн-канал продаж 24/7 по всему Кыргызстану"),
         ("Меньше нагрузки на филиалы", "Рутина (заявки, справки, оплата) уходит в приложение"),
         ("Быстрее решения", "Автоматическая проверка через Тундук и «Ишеним»"),
         ("Больше повторных займов", "Клиент всегда видит предложения и свою историю")]
for i, (h, b) in enumerate(gains):
    card(s, 0.7 + (i % 2) * 4.1, 1.9 + (i // 2) * 2.3, 3.9, 2.1, h, b)
box(s, 9.1, 1.9, 3.55, 4.4, ORANGE)
text(s, 9.4, 2.15, 3.0, 0.5, "Следующие шаги", 19, WHITE, True)
text(s, 9.4, 2.8, 3.0, 3.4, "1. Утвердить состав MVP\n2. Доступ к API АБС MFSys\n3. Подключение к Тундук и «Ишеним»\n4. Дизайн → разработка MVP\n5. Пилот на части клиентов", 14, WHITE, spacing=1.5)

prs.save(OUT); print("saved", OUT)
