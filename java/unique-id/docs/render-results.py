"""Regenerate the two data figures, the JMH tables and, optionally, marked excerpts in a Markdown file.

Run with Python 3 from any directory. The CSVs are outputs of examples.sh.
"""
import argparse
import csv
import math
from pathlib import Path
from xml.sax.saxutils import escape

DOCS = Path(__file__).resolve().parent
RESULTS = DOCS.parent / "results/jdk26-revision2"
ASSETS = DOCS / "assets"
COLORS = ("#075da2", "#995311", "#117660")
LABELS = {
    "timeRandomText": "Time + random", "processRandomText": "Time + PID + random",
    "fullRandomText": "Time + PID + thread + random", "fullCounterText": "Time + PID + thread + counter",
    "uuid4": "UUIDv4", "jdkUuid7": "JDK UUIDv7", "jugUuid7": "JUG UUIDv7",
    "ulid": "ULID", "tsidLong": "TSID as long", "uuid4Text": "UUIDv4 text",
    "jdkUuid7Text": "JDK UUIDv7 text", "jugUuid7Text": "JUG UUIDv7 text",
    "ulidText": "ULID text", "tsidText": "TSID text", "counter": "AtomicLong",
    "sharedRandom64": "Shared Random", "threadLocal64": "ThreadLocalRandom",
    "split64": "Per-thread SplittableRandom", "formatUuid": "Format UUID",
    "formatUlid": "Format ULID", "formatTsid": "Format TSID",
}
TEXT = ("timeRandomText", "processRandomText", "fullRandomText", "fullCounterText",
        "uuid4Text", "jdkUuid7Text", "jugUuid7Text", "ulidText", "tsidText")
VALUES = ("uuid4", "jdkUuid7", "jugUuid7", "ulid", "tsidLong")
SCALE = ("counter", "sharedRandom64", "threadLocal64", "split64")


def write_if_changed(path, content):
    data = content.encode("utf-8")
    if not path.exists() or path.read_bytes() != data:
        path.write_bytes(data)


def read_csv(path):
    with path.open(newline="") as stream:
        return list(csv.DictReader(stream))


def measurements():
    scores = {}
    files = []
    for group in ("composite", "scalability", "libraries", "formatting"):
        for path in sorted((RESULTS / group).glob("t*.csv")):
            files.append(path.relative_to(RESULTS))
            for row in read_csv(path):
                name = row["Benchmark"].split("Benchmark.", 1)[1]
                if ":" in name and not name.endswith(":gc.alloc.rate.norm"):
                    continue
                key = (name, row["Mode"], int(row["Threads"]))
                if key in scores or int(row["Samples"]) != 15:
                    raise ValueError(f"Unexpected repeated key or sample count: {key} in {path}")
                expected_unit = "B/op" if ":" in name else {"avgt": "us/op", "thrpt": "ops/us"}[row["Mode"]]
                if row["Unit"] != expected_unit:
                    raise ValueError(f"{path}: expected {expected_unit}, got {row['Unit']}")
                factor = 1000 if row["Unit"] == "us/op" else 1
                scores[key] = (float(row["Score"]) * factor, float(row["Score Error (99.9%)"]) * factor)
    return scores, files


def number(value):
    if value == 0:
        return "0"
    if abs(value) < 0.001:
        return f"{value:.1e}"
    digits = 1 - math.floor(math.log10(abs(value)))
    return f"{round(value, digits):,.{max(0, digits)}f}"


def estimate(score):
    mean, error = score
    # Round the mean at the precision of the error, keep at most three significant digits.
    digits = max(0, min(2 - math.floor(math.log10(max(abs(mean), 1e-12))),
                        1 - math.floor(math.log10(max(error, 1e-12)))))
    return f"{mean:,.{digits}f} ± {number(error)}"


def table(headers, rows):
    return "\n".join("| " + " | ".join(row) + " |" for row in
                     [headers, ["---"] + ["---:"] * (len(headers) - 1), *rows])


def text(x, y, value, size=15, anchor="start"):
    return f'<text x="{x}" y="{y}" text-anchor="{anchor}" font-size="{size}">{escape(str(value))}</text>'


def line(x1, y1, x2, y2, color="#c6ced1", width=1, dash="none"):
    return f'<path d="M{x1:.2f} {y1:.2f} L{x2:.2f} {y2:.2f}" fill="none" stroke="{color}" stroke-width="{width}" stroke-dasharray="{dash}"/>'


def plot(filename, title, description, series, x_ticks, y_ticks, x_map, y_map,
         x_label, y_label, legend, floor):
    elements = [f'<svg xmlns="http://www.w3.org/2000/svg" width="460" height="388" viewBox="0 0 460 388" role="img" aria-labelledby="title desc">',
                f'<title id="title">{escape(title)}</title><desc id="desc">{escape(description)}</desc>',
                '<rect width="460" height="388" rx="12" fill="#fafbf9"/>',
                '<g font-family="system-ui,sans-serif" fill="#162431">',
                text(16, 29, title, 20), text(16, 55, y_label, 15)]
    for v, label in y_ticks:
        y = y_map(v)
        elements += [line(58, y, 427, y), text(50, y + 5, label, 14, "end")]
    for v, label in x_ticks:
        x = x_map(v)
        elements += [line(x, 278, x, 283), text(x, 301, label, 14, "middle")]
    elements.append(text(242, 325, x_label, 15, "middle"))
    for i, points in enumerate(series):
        color = COLORS[i]
        dash = ("none", "7 3", "2 3")[i]
        coords = " ".join(f"{x_map(x):.2f},{y_map(y):.2f}" for x, y, _ in points)
        elements.append(f'<polyline points="{coords}" fill="none" stroke="{color}" stroke-width="2.7" stroke-dasharray="{dash}"/>')
        for x, y, err in points:
            if err:
                xx = x_map(x)
                top, bottom = y_map(y + err), y_map(max(floor, y - err))
                elements.extend([line(xx, top, xx, bottom, color), line(xx-4, top, xx+4, top, color),
                                 line(xx-4, bottom, xx+4, bottom, color),
                                 f'<circle cx="{xx:.2f}" cy="{y_map(y):.2f}" r="3" fill="{color}"/>'])
        # Use separate rows for the long Java class names.
        xx, yy, label = legend[i]
        elements.extend([line(xx, yy-5, xx+17, yy-5, color, 3, dash), text(xx+22, yy, label, 15)])
    elements.append("</g></svg>")
    write_if_changed(ASSETS / filename, "\n".join(elements) + "\n")


def figures(scores):
    rows = read_csv(RESULTS / "probability-curve.csv")
    series = [[(int(r["draws"]), 100 * float(r[str(bits)]), 0) for r in rows] for bits in (16, 32, 64)]
    plot("collision-probability.svg", "Chance of at least one collision",
         "Birthday probability for independent uniform draws in 16-, 32- and 64-bit spaces.", series,
         [(10**n, f"10{str(n).translate(str.maketrans('0123456789','⁰¹²³⁴⁵⁶⁷⁸⁹'))}") for n in (1,3,5,7,9,11)],
         [(n, f"{n}%") for n in (0,25,50,75,100)], lambda n: 58+(math.log10(n)-1)*36.9,
         lambda p: 278-2*p, "Number of draws (log scale)", "Probability (%)",
         [(48,362,"16 bits"),(185,362,"32 bits"),(319,362,"64 bits")], 0)
    series = [[(n, *scores[name, "thrpt", n]) for n in (1,2,4,8)] for name in SCALE[:3]]
    upper = math.ceil(math.log10(max(y + e for points in series for _,y,e in points)))
    floor = 0.1
    plot("benchmark-scalability.svg", "Shared and per-thread generation",
         "Aggregate throughput with JMH 99.9% error bars on log axes. Lower bars clipped at 0.1 million operations per second.",
         series, [(n, str(n)) for n in (1,2,4,8)],
         [(10**i, f"{10**i:g}") for i in range(-1,upper+1)],
         lambda n: 58+math.log2(n)*123, lambda y: 278-200*(math.log10(y)+1)/(upper+1),
         "Worker threads (log₂ spacing)", "Million operations/s (log scale, 99.9% intervals)",
         [(23,354,"AtomicLong"),(174,354,"Shared Random"),(23,379,"ThreadLocalRandom")], floor)


def main(article=None):
    scores, files = measurements()
    def score(name, mode, n):
        return estimate(scores[name, mode, n])

    def allocation(name, mode, n):
        mean, error = scores[name + ":gc.alloc.rate.norm", mode, n]
        if mean < 0.01:
            return "<0.01"
        if error >= 0.5:
            return estimate((mean, error))
        return f"{mean:.0f}" if mean >= 1 else number(mean)

    figures(scores)
    sections = ["# Focused OpenJDK 26 benchmark results",
                "Means ± JMH's reported 99.9% error. Average time is ns/op, aggregate throughput is million ops/s. Allocation is normalized B/op from the same trial, rounded to bytes above 1 B/op. Allocation errors of at least half a byte are shown. The raw CSVs retain the unrounded scores, units and errors for each profiler measurement.",
                "Three forks, five 1 s warm-up and five 1 s measurement iterations per fork, 256 MiB fixed heap, GC profiler. The environment file in each group records its exact command, date and machine configuration.",
                "Raw files: " + ", ".join(f"[{p}]({p})" for p in files) + "."]
    for title, names, modes, threads in [
        ("Complete composite strings and UUIDv4 text", TEXT[:5], ("avgt","thrpt"), (1,4,8)),
        ("Shared and per-thread numeric generation", SCALE, ("thrpt",), (1,2,4,8)),
        ("UUID and ULID objects", VALUES[:-1], ("avgt",), (1,4,8)),
        ("TSID as a primitive long", ("tsidLong",), ("avgt",), (1,4,8)),
        ("Complete library and JDK v7 strings", TEXT[5:], ("avgt",), (1,4,8)),
        ("Formatting pre-generated values", ("formatUuid","formatUlid","formatTsid"), ("avgt",), (1,))]:
        sections.append("## " + title)
        for mode in modes:
            rows = [[LABELS[name], str(n), score(name,mode,n), allocation(name,mode,n)]
                    for name in names for n in threads]
            sections.append(table(["Operation","Workers","ns/op" if mode == "avgt" else "M ops/s","B/op"],rows))
    repeat_path = RESULTS / "repeat-8/t8.csv"
    repeated = []
    for row in read_csv(repeat_path):
        method = row["Benchmark"].split("Benchmark.", 1)[1]
        if ":" in method:
            continue
        if row["Threads"] != "8" or row["Mode"] != "thrpt" or row["Unit"] != "ops/us" or row["Samples"] != "24":
            raise ValueError(f"Unexpected repeat configuration in {repeat_path}")
        repeated.append([LABELS[method], score(method, "thrpt", 8),
                         estimate((float(row["Score"]), float(row["Score Error (99.9%)"])))])
    if len(repeated) != 3:
        raise ValueError(f"Expected three eight-worker repeat scores in {repeat_path}")
    sections.extend(["## Longer repeat of the eight-worker random composites",
                     "The three original intervals overlapped. All three methods were repeated together using four forks, five 1 s warm-ups and six 2 s measurements per fork. Both runs are retained. The second run occurred later on the same host. [Repeat CSV](repeat-8/t8.csv) · [Environment](repeat-8/environment.txt).",
                     table(["Complete string", "First run, M ops/s", "Repeat, M ops/s"], repeated)])
    write_if_changed(RESULTS / "summary.md", "\n\n".join(sections)+"\n")
    if article is None:
        return

    excerpts = {
        "values": table(["Returned value","ns/op, 1 worker","B/op"],
                        [[LABELS[name], score(name,"avgt",1), allocation(name,"avgt",1)] for name in VALUES[:-1]])
                  + "\n\nFor the eight-byte TSID I also measured the call that unwraps the result to a primitive long. "
                  + f"It took {score('tsidLong','avgt',1)} ns/op and allocated {allocation('tsidLong','avgt',1)} B/op at one worker.",
        "text": table(["Complete string","ns/op, 1 worker","B/op"],
                      [[LABELS[name], score(name,"avgt",1), allocation(name,"avgt",1)] for name in TEXT]),
        "scale": table(["Numeric generator","1 worker, M ops/s","8 workers, M ops/s"],
                       [[LABELS[name], score(name,"thrpt",1), score(name,"thrpt",8)] for name in SCALE])
    }
    content = article.read_bytes().decode("utf-8")
    for key, snippet in excerpts.items():
        start, end = f"<!-- jmh-{key} -->", f"<!-- /jmh-{key} -->"
        before, rest = content.split(start)
        _, after = rest.split(end)
        content = before + start + "\n\n" + snippet + "\n\n" + end + after
    write_if_changed(article, content)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--article", type=Path, metavar="MARKDOWN",
                        help="also update the three marked JMH excerpts in this file")
    main(parser.parse_args().article)
