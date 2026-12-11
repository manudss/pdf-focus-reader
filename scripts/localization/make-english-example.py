#!/usr/bin/env python3
"""Rebuild the original English sample (requires ReportLab and Pillow)."""
from pathlib import Path
from io import BytesIO
from textwrap import wrap
from PIL import Image, ImageDraw, ImageFont
from reportlab.pdfgen.canvas import Canvas

OUT = Path(__file__).resolve().parents[2] / 'app/src/main/assets/examples/getting-started.pdf'
W, H = 595, 842
C = Canvas(str(OUT), pagesize=(W, H), invariant=True)
C.setTitle('PDF Focus - Getting started')
C.setAuthor('PDF Focus')
GREEN, INK, PALE, GRAY = '#326D5D', '#2A2527', '#EFF6F0', '#5B6360'

def text(x, top, value, size=12, bold=False, color=INK, font=None):
    C.setFillColor(color)
    C.setFont(font or ('Helvetica-Bold' if bold else 'Helvetica'), size)
    C.drawString(x, H-top, value)

def box(x, top, w, h, fill=PALE):
    C.setFillColor(fill)
    C.roundRect(x, H-top-h, w, h, 8, fill=1, stroke=0)

def para(x, top, value, width=73, size=12, leading=17):
    for i, line in enumerate(wrap(value, width=width)):
        text(x, top+i*leading, line, size)

def title(kicker, heading, description):
    text(42, 53, kicker.upper(), 11, True, GREEN)
    text(42, 94, heading, 30, True)
    text(42, 121, description, 12, False, GRAY)

def card(top, heading, value):
    box(42, top, 511, 103)
    text(59, top+27, heading, 16, True, GREEN)
    para(59, top+52, value)

def next_page(n):
    text(42, 806, f'PDF Focus / Getting started                                           {n} / 9', 10, False, GRAY)
    C.showPage()

title('Original practice document', 'Read without chasing columns.', 'An offline reader for newspapers, magazines, scans and comics.')
for i, (h, p) in enumerate([
    ('1. Open a PDF', 'Try this fictional document or open one of your own.'),
    ('2. Check the blocks', 'Use the suggested layout or add and adjust your own frames.'),
    ('3. Set the order', 'Tap the blocks in the order you want to read them.'),
    ('4. Read', 'Scroll through your chosen blocks, one after another.')
]):
    card(165+i*124, h, p)
next_page(1)

title('Quick guide', 'Four gestures to try', 'Open Menu > Replay tutorial to practice with this document.')
for i,(h,p) in enumerate([
    ('Select', 'Tap blocks in order. To select several quickly, hold one finger on the page and slide over them.'),
    ('Remove', 'Hold two fingers down and slide over a selected block. You can also use Remove and tap numbered blocks.'),
    ('Zoom', 'In reading view, spread two fingers to zoom in, or pinch them together to zoom out.'),
    ('Change page', 'In page view, swipe left or right. You can also use the page buttons, slider or overview.')
]):
    card(154+i*119,h,p)
next_page(2)

title('Exercise 1 / a newspaper in columns', 'Choose your reading order', 'Try the article on the left, then the two shorter pieces on the right.')
text(42, 174, 'THE MORNING GAZETTE', 27, True, GREEN)
text(42, 195, 'Fictional edition / Issue 01', 11, False, GRAY)
text(44, 229, 'A garden above the school', 16, True)
for i,p in enumerate([
    'At Alder Hill School, twenty wooden crates have turned an empty roof into a garden. The students planted radishes, salad greens and strawberries in the first week of spring.',
    'Each class waters the beds for one week. On Fridays, the students weigh the harvest and sketch the leaves in a notebook. The kitchen uses whatever arrives before lunch.',
    'After a night of heavy rain, the students built a cover for the smallest plants. The first crate to bloom drew bees and a pair of curious sparrows.',
    'The project ends with an open afternoon. Visitors can read the notebooks, see the planters and take home seeds for a windowsill garden.'
]):
    para(44, 251+i*83, p, 40, 11, 14)
C.setStrokeColor('#D1E5D7'); C.line(294,H-222,294,H-602)
text(316, 229, 'Music at the town hall', 16, True)
para(316, 253, 'The town band rehearses every Thursday. The winter concert opens with a march and closes with a new waltz. Admission is free. Arrive early if you would like a seat near the stage.', 39, 11, 15)
para(316, 352, 'The musicians will stay after the concert to show how the instruments work. Children can try the smallest drums.', 39, 11, 15)
text(316, 449, 'Mist before breakfast', 16, True)
para(316, 473, 'Low clouds will hang over the valley in the morning, but the sky should clear in the afternoon. A light jacket is enough in town. Take gloves if you cycle over the hill.', 39, 11, 15)
para(316, 567, 'Look for frost on bridges and shaded paths early the next day.', 39, 11, 15)
card(675, 'Try it', 'Check the frames around the three parts, tap them in order, then choose Read. Leave the headline out if you like.')
next_page(3)

title('Exercise 2 / difficult text', 'Check the printed page', 'OCR can misread type, names and numbers. The original stays available.')
card(160, 'Line breaks and hyphens', 'Compare the OCR text with Original when a word is split across lines. Check real hyphens as well as broken words.')
box(42, 285, 511, 104)
text(59, 315, 'The volunteers finished their news- ', 18, True)
text(59, 345, 'letter just before the school closed.', 18, True)
card(412, 'Decorative type', 'Large initial letters and stylized headings can be hard to read automatically. Use the PDF excerpt to check uncertain text.')
card(535, 'Times, names and prices', 'Try reading this notice: Birch Hall, 12 January, 8:30 pm. Tickets: $4.50. Check important details against the source.')
next_page(4)

title('Reading settings', 'Three ways to view a block', 'Switch views as you read. The original file never changes.')
card(160, 'Original', 'Shows the PDF as it is. Use this for images, comics or to check the source.')
card(287, 'Cleaned', 'Reduces noise and slightly thickens letters in scanned text. Switch back to Original if the scan looks worse.')
card(414, 'OCR text', 'Shows recognized text in an adjustable font size. Text recognition can make mistakes and does not translate documents.')
card(541, 'Compare the text', 'In Enhanced OCR, tap an underlined passage to compare the corrected and raw text with the original excerpt. Proofreading is especially useful in languages other than French.')
next_page(5)

title('Comics and manga', 'Read a comic panel by panel', 'Try the original comic on the next page.')
card(160, '1. Use Comics or Manga mode', 'Preview the suggested panels before applying them. Use Manga for right-to-left ordering or set the order yourself.')
card(285, '2. Fix the frames if needed', 'If the app misses a panel, choose Add and draw a frame. Pick Image. Double-tap an existing block to edit it.')
card(410, '3. Keep the artwork', 'Choose Original to see the entire panel. Tap to see more detail, then pan sideways or scroll to the next panel.')
card(535, 'When panels are hard to separate', 'Borderless, diagonal or irregular panels may need manual frames. Check the preview before reading.')
next_page(6)

title('Exercise 3 / a fictional comic', 'A newspaper in your pocket', 'Start at the upper left and work across each row.')
for i, phrase in enumerate(['Can you read that?', 'The print is tiny.', 'Choose the panels.', 'Put them in order.', 'Now just scroll.', 'Even for comics!']):
    x, top=42+(i%2)*263,158+(i//2)*194
    box(x,top,248,174, ['#EDF6EC','#F7E9DE','#E6F0F8'][i//2])
    text(x+15,top+24,str(i+1),14,True,GREEN)
    C.setStrokeColor(GREEN);C.setLineWidth(2);C.setFillColor('#FFFFFF')
    C.roundRect(x+31,H-top-66,198,39,13,fill=1,stroke=1)
    text(x+45,top+51,phrase,13,True)
    C.circle(x+105,H-top-101,18,fill=1,stroke=1)
    C.line(x+105,H-top-120,x+103,H-top-155)
    C.line(x+103,H-top-132,x+75,H-top-128)
    C.line(x+103,H-top-132,x+134,H-top-121)
    C.line(x+103,H-top-155,x+79,H-top-164)
    C.line(x+103,H-top-155,x+130,H-top-164)
next_page(7)

title('Practice on your own', 'Pick another exercise', 'This sample and its illustrations are original and fictional.')
card(155, 'Pages 3 and 7', 'Prepare the newspaper blocks or comic panels. Try adding, merging, splitting or reordering them.')
card(283, 'Compare the three views', 'Switch from Original to Cleaned and OCR text. Try changing the OCR text size under Settings.')
card(411, 'Page 9: image only', 'The next page is a picture of a notice. Read it in Original, or try OCR text when you want selectable, resizable reading text.')
card(539, 'Then open your own PDF', 'PDF Focus Reader works with files you choose on this device. It does not send the document to any server.')
next_page(8)

img=Image.new('RGB',(1190,1684),'#F5F2E9');d=ImageDraw.Draw(img)
regular='/usr/share/fonts/truetype/dejavu/DejaVuSerif.ttf'
bold='/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf'
d.rectangle((86,90,1104,1580),outline='#326D5D',width=5)
for y,msg,size,font in [
    (180,'ALDER HILL BULLETIN',60,bold), (275,'Fictional community notice',30,regular),
    (405,'The library opens early',48,bold), (507,'On Saturdays, the reading room opens',36,regular),
    (567,'at 9 am instead of 10 am. Bring your',36,regular), (627,'library card to borrow up to six books.',36,regular),
    (760,'At noon, the courtyard hosts a free',36,regular), (820,'seed swap. Put your seeds in a paper',36,regular),
    (880,'envelope with the name on the front.',36,regular), (1200,'This page contains an image only.',31,regular),
]:
    d.text((143,y),msg,font=ImageFont.truetype(font,size),fill='#292723')
buf=BytesIO();img.save(buf,format='PNG');buf.seek(0)
from reportlab.lib.utils import ImageReader
C.drawImage(ImageReader(buf),0,0,W,H);C.showPage();C.save()
