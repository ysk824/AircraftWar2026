"""把项目文档用的 Markdown（标题/段落/列表/引用/表格/粗体/行内代码）转换成排版规整的 .docx。

用法：python md2docx.py <input.md> <output.docx>
"""
import re
import sys

from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_LINE_SPACING
from docx.oxml.ns import qn
from docx.shared import Pt, RGBColor, Cm

BODY_EAST_ASIA = "宋体"
BODY_LATIN = "Times New Roman"
MONO = "Consolas"


def set_run_font(run, size=Pt(12), bold=None, color=None, mono=False):
    run.font.size = size
    if bold is not None:
        run.bold = bold
    if color is not None:
        run.font.color.rgb = color
    latin = MONO if mono else BODY_LATIN
    # 等宽字体一般不含中文字形，中文注释交给宋体，避免出现方框
    east = BODY_EAST_ASIA
    run.font.name = latin
    rpr = run._element.get_or_add_rPr()
    rfonts = rpr.find(qn("w:rFonts"))
    if rfonts is None:
        rfonts = rpr.makeelement(qn("w:rFonts"), {})
        rpr.append(rfonts)
    rfonts.set(qn("w:eastAsia"), east)
    rfonts.set(qn("w:ascii"), latin)
    rfonts.set(qn("w:hAnsi"), latin)


def shade_paragraph(paragraph, fill):
    """给段落加底色（代码块用浅灰，和正文区分）。"""
    ppr = paragraph._p.get_or_add_pPr()
    shd = ppr.makeelement(qn("w:shd"), {})
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:color"), "auto")
    shd.set(qn("w:fill"), fill)
    ppr.append(shd)


def add_code_block(document, code_lines):
    """等宽、小字号、不加段距地输出一段代码。"""
    for line in code_lines:
        p = document.add_paragraph()
        pf = p.paragraph_format
        pf.space_before = Pt(0)
        pf.space_after = Pt(0)
        pf.line_spacing = 1.0
        pf.left_indent = Cm(0.4)
        r = p.add_run(line if line.strip() else " ")
        set_run_font(r, size=Pt(8.5), mono=True)
        shade_paragraph(p, "F2F4F6")
    document.add_paragraph().paragraph_format.space_after = Pt(2)



INLINE = re.compile(r"(\*\*.+?\*\*|`[^`]+`)")


def add_inline(paragraph, text, size=Pt(12), color=None):
    for part in INLINE.split(text):
        if not part:
            continue
        if part.startswith("**") and part.endswith("**") and len(part) > 4:
            r = paragraph.add_run(part[2:-2])
            set_run_font(r, size=size, bold=True, color=color)
        elif part.startswith("`") and part.endswith("`") and len(part) > 2:
            r = paragraph.add_run(part[1:-1])
            set_run_font(r, size=Pt(size.pt - 1), color=color, mono=True)
        else:
            r = paragraph.add_run(part)
            set_run_font(r, size=size, color=color)


def style_body(document):
    style = document.styles["Normal"]
    style.font.size = Pt(12)
    style.font.name = BODY_LATIN
    style.element.rPr.rFonts.set(qn("w:eastAsia"), BODY_EAST_ASIA)
    pf = style.paragraph_format
    pf.line_spacing_rule = WD_LINE_SPACING.MULTIPLE
    pf.line_spacing = 1.45
    pf.space_after = Pt(4)
    for name, size in (("Heading 1", 16), ("Heading 2", 14), ("Heading 3", 12.5)):
        st = document.styles[name]
        st.font.size = Pt(size)
        st.font.bold = True
        st.font.color.rgb = RGBColor(0x1F, 0x3B, 0x63)
        st.font.name = BODY_LATIN
        st.element.rPr.rFonts.set(qn("w:eastAsia"), "黑体")
        st.paragraph_format.space_before = Pt(12)
        st.paragraph_format.space_after = Pt(6)


def parse_table_row(line):
    cells = [c.strip() for c in line.strip().strip("|").split("|")]
    return cells


def main(src, dst):
    lines = open(src, encoding="utf-8").read().splitlines()
    document = Document()
    section = document.sections[0]
    section.left_margin = section.right_margin = Cm(2.6)
    section.top_margin = section.bottom_margin = Cm(2.4)
    style_body(document)

    i = 0
    first_heading_done = False
    while i < len(lines):
        raw = lines[i]
        line = raw.strip()
        if not line:
            i += 1
            continue

        # 代码块
        if line.startswith("```"):
            code = []
            i += 1
            while i < len(lines) and not lines[i].strip().startswith("```"):
                code.append(lines[i].rstrip())
                i += 1
            i += 1  # 跳过结束围栏
            add_code_block(document, code)
            continue

        # 表格
        if line.startswith("|") and i + 1 < len(lines) and re.match(r"^\|[\s:|-]+\|$", lines[i + 1].strip()):
            header = parse_table_row(line)
            rows = []
            i += 2
            while i < len(lines) and lines[i].strip().startswith("|"):
                rows.append(parse_table_row(lines[i].strip()))
                i += 1
            table = document.add_table(rows=1, cols=len(header))
            table.style = "Table Grid"
            table.alignment = WD_TABLE_ALIGNMENT.CENTER
            table.autofit = True
            for idx, text in enumerate(header):
                cell = table.rows[0].cells[idx]
                cell.paragraphs[0].text = ""
                add_inline(cell.paragraphs[0], text, size=Pt(10.5))
                for r in cell.paragraphs[0].runs:
                    r.bold = True
                cell.paragraphs[0].alignment = WD_ALIGN_PARAGRAPH.CENTER
            for row in rows:
                cells = table.add_row().cells
                for idx in range(len(header)):
                    text = row[idx] if idx < len(row) else ""
                    cells[idx].paragraphs[0].text = ""
                    add_inline(cells[idx].paragraphs[0], text, size=Pt(10.5))
            document.add_paragraph()
            continue

        # 引用
        if line.startswith(">"):
            text = line.lstrip(">").strip()
            while i + 1 < len(lines) and lines[i + 1].strip().startswith(">"):
                i += 1
                text += lines[i].strip().lstrip(">").strip()
            p = document.add_paragraph()
            add_inline(p, text, size=Pt(10.5), color=RGBColor(0x55, 0x55, 0x55))
            p.paragraph_format.left_indent = Cm(0.8)
            i += 1
            continue

        # 标题
        m = re.match(r"^(#+)\s+(.*)$", line)
        if m:
            level = len(m.group(1))
            text = m.group(2).strip()
            if level == 1 and not first_heading_done:
                first_heading_done = True
                p = document.add_paragraph()
                p.alignment = WD_ALIGN_PARAGRAPH.CENTER
                add_inline(p, text, size=Pt(20))
                for r in p.runs:
                    r.bold = True
                p.paragraph_format.space_after = Pt(18)
            else:
                h = document.add_heading(level=min(level - 1, 3) or 1)
                h.text = ""
                add_inline(h, text, size=Pt({1: 16, 2: 14, 3: 12.5}[min(level - 1, 3) or 1]))
                for r in h.runs:
                    r.bold = True
                    r.font.color.rgb = RGBColor(0x1F, 0x3B, 0x63)
            i += 1
            continue

        # 列表
        if re.match(r"^[-*]\s+", line) or re.match(r"^\d+\.\s+", line):
            ordered = bool(re.match(r"^\d+\.\s+", line))
            text = re.sub(r"^([-*]|\d+\.)\s+", "", line)
            p = document.add_paragraph(style="List Number" if ordered else "List Bullet")
            add_inline(p, text)
            p.paragraph_format.space_after = Pt(2)
            i += 1
            continue

        # 普通段落
        p = document.add_paragraph()
        add_inline(p, line)
        p.paragraph_format.first_line_indent = Cm(0.0)
        i += 1

    document.save(dst)
    print("saved", dst)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
