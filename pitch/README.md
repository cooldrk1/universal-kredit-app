# Презентация и баннер «Универсал Кредит»

- Universal-Kredit-presentation.pptx — презентация (10 слайдов). Все тексты, плашки и картинки редактируются прямо в PowerPoint.
- Universal-Kredit-presentation.pdf — та же презентация для отправки.
- build_presentation.py — исходник презентации: тексты и цвета в начале файла; `pip install python-pptx` → `python build_presentation.py`.
- screens/ — экраны приложения (11.png … 74.png: первая цифра — номер макета, вторая — телефон слева направо).
- banner/banner.html — баннер 1200×628: тексты в разметке, цвета и размер в `:root`. banner.png — готовая картинка (2x). Перерисовать: `node render_banner.js`.
