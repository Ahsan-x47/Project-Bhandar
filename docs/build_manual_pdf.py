from html import escape
from pathlib import Path

from bs4 import BeautifulSoup
from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.lib.units import mm
from reportlab.platypus import (
    Flowable,
    LongTable,
    PageBreak,
    Paragraph,
    SimpleDocTemplate,
    Spacer,
    Table,
    TableStyle,
)

ROOT = Path(__file__).resolve().parent
SOURCE = ROOT / "user-manual.html"
OUTPUT = ROOT / "Bhandar User Manual.pdf"
INK = colors.HexColor("#17231d")
GREEN = colors.HexColor("#176846")
ORANGE = colors.HexColor("#df762e")
PALE = colors.HexColor("#f2f6f2")
MUTED = colors.HexColor("#5e6a62")

styles = getSampleStyleSheet()
styles.add(ParagraphStyle(name="CoverBrand", parent=styles["Normal"], fontName="Helvetica-Bold", fontSize=11, textColor=ORANGE, spaceAfter=12))
styles.add(ParagraphStyle(name="CoverTitle", parent=styles["Title"], fontName="Helvetica-Bold", fontSize=32, leading=38, textColor=INK, alignment=0, spaceAfter=12))
styles.add(ParagraphStyle(name="CoverSubtitle", parent=styles["Normal"], fontSize=16, leading=23, textColor=MUTED, spaceAfter=14))
styles.add(ParagraphStyle(name="CoverMeta", parent=styles["Normal"], fontSize=9, leading=14, textColor=MUTED))
styles.add(ParagraphStyle(name="SectionHeading", parent=styles["Heading1"], fontName="Helvetica-Bold", fontSize=19, leading=23, textColor=INK, spaceAfter=9, keepWithNext=True))
styles.add(ParagraphStyle(name="SubHeading", parent=styles["Heading2"], fontName="Helvetica-Bold", fontSize=12, leading=15, textColor=GREEN, spaceBefore=8, spaceAfter=4, keepWithNext=True))
styles.add(ParagraphStyle(name="BodyManual", parent=styles["BodyText"], fontName="Helvetica", fontSize=9.5, leading=14, textColor=INK, spaceAfter=5))
styles.add(ParagraphStyle(name="ListManual", parent=styles["BodyManual"], leftIndent=13, firstLineIndent=-9, spaceAfter=3))
styles.add(ParagraphStyle(name="TableHeadManual", parent=styles["BodyManual"], fontName="Helvetica-Bold", fontSize=8.5, leading=11, textColor=GREEN, spaceAfter=0))
styles.add(ParagraphStyle(name="TableCellManual", parent=styles["BodyManual"], fontSize=8.3, leading=11, spaceAfter=0))
styles.add(ParagraphStyle(name="CalloutManual", parent=styles["BodyManual"], fontSize=9, leading=13, spaceAfter=0))
styles.add(ParagraphStyle(name="CodeManual", parent=styles["Code"], fontName="Courier", fontSize=8, leading=11, backColor=PALE, borderColor=colors.HexColor("#dce4de"), borderWidth=.5, borderPadding=6, spaceBefore=3, spaceAfter=7))


def markup(element):
    return element.decode_contents().replace("<code>", '<font name="Courier">').replace("</code>", "</font>")


def add_table(element, story):
    rows = []
    for row_index, tr in enumerate(element.find_all("tr", recursive=True)):
        cells = []
        for cell in tr.find_all(["th", "td"], recursive=False):
            style = styles["TableHeadManual"] if row_index == 0 or cell.name == "th" else styles["TableCellManual"]
            cells.append(Paragraph(markup(cell), style))
        if cells:
            rows.append(cells)
    if not rows:
        return
    widths = [None] * max(map(len, rows))
    table = LongTable(rows, colWidths=widths, repeatRows=1, hAlign="LEFT")
    table.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, 0), PALE),
        ("TEXTCOLOR", (0, 0), (-1, 0), GREEN),
        ("GRID", (0, 0), (-1, -1), .35, colors.HexColor("#dce4de")),
        ("VALIGN", (0, 0), (-1, -1), "TOP"),
        ("LEFTPADDING", (0, 0), (-1, -1), 6),
        ("RIGHTPADDING", (0, 0), (-1, -1), 6),
        ("TOPPADDING", (0, 0), (-1, -1), 5),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 5),
    ]))
    story.extend([table, Spacer(1, 5)])


def add_section(section, story, first):
    if not first:
        story.append(PageBreak())
    for element in section.find_all(recursive=False):
        if element.name == "h2":
            story.append(Paragraph(markup(element), styles["SectionHeading"]))
        elif element.name == "h3":
            story.append(Paragraph(markup(element), styles["SubHeading"]))
        elif element.name == "p":
            story.append(Paragraph(markup(element), styles["BodyManual"]))
        elif element.name in ("ul", "ol"):
            ordered = element.name == "ol"
            for index, item in enumerate(element.find_all("li", recursive=False), 1):
                bullet = f"{index}." if ordered else "&#8226;"
                story.append(Paragraph(f"{bullet} {markup(item)}", styles["ListManual"]))
            story.append(Spacer(1, 4))
        elif element.name == "table":
            add_table(element, story)
        elif element.name == "pre":
            story.append(Paragraph(escape(element.get_text()), styles["CodeManual"]))
        elif element.name == "div" and "callout" in element.get("class", []):
            box = Table([[Paragraph(markup(element), styles["CalloutManual"])]], colWidths=[176 * mm])
            box.setStyle(TableStyle([
                ("BACKGROUND", (0, 0), (-1, -1), PALE if "warning" not in element.get("class", []) else colors.HexColor("#fff5ee")),
                ("BOX", (0, 0), (-1, -1), .6, GREEN if "warning" not in element.get("class", []) else ORANGE),
                ("LEFTPADDING", (0, 0), (-1, -1), 8),
                ("RIGHTPADDING", (0, 0), (-1, -1), 8),
                ("TOPPADDING", (0, 0), (-1, -1), 7),
                ("BOTTOMPADDING", (0, 0), (-1, -1), 7),
            ]))
            story.extend([box, Spacer(1, 7)])


def add_cover(cover, story):
    story.extend([Spacer(1, 42 * mm), Paragraph("BHANDAR", styles["CoverBrand"]),
                  Paragraph("User Manual", styles["CoverTitle"]),
                  Paragraph("A practical guide to setting up a store, managing inventory, processing sales, and administering user access.", styles["CoverSubtitle"]),
                  Spacer(1, 34 * mm), Paragraph("For store administrators, managers, and cashiers<br/>Version 1.0 · December 2026", styles["CoverMeta"]), PageBreak()])


def footer(canvas, document):
    canvas.saveState()
    canvas.setStrokeColor(colors.HexColor("#dce4de"))
    canvas.line(17 * mm, 14 * mm, 193 * mm, 14 * mm)
    canvas.setFont("Helvetica", 8)
    canvas.setFillColor(MUTED)
    canvas.drawRightString(193 * mm, 9 * mm, f"Bhandar User Manual  |  {document.page}")
    canvas.restoreState()


def main():
    soup = BeautifulSoup(SOURCE.read_text(encoding="utf-8"), "html.parser")
    story = []
    cover = soup.select_one(".cover")
    if cover:
        add_cover(cover, story)
    sections = soup.select("body > section")
    for index, section in enumerate(sections):
        add_section(section, story, first=index == 0)
    doc = SimpleDocTemplate(str(OUTPUT), pagesize=A4, rightMargin=17 * mm, leftMargin=17 * mm,
                            topMargin=17 * mm, bottomMargin=20 * mm, title="Bhandar User Manual",
                            author="Bhandar")
    doc.build(story, onFirstPage=footer, onLaterPages=footer)
    print(f"Created {OUTPUT}")


if __name__ == "__main__":
    main()
