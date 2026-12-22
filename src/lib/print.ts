/** Printing and PDF files through the system print service. */
import { printAsync, printToFileAsync } from "expo-print";
import { File, Paths } from "expo-file-system";
import { shareAsync } from "expo-sharing";

export const escapeHtml = (value: string) => value.replace(/[&<>"]/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" })[c]!);

const page = (body: string) => `<!doctype html><html><head><meta charset="utf-8"><style>
body{font:11pt sans-serif;color:#39301f;margin:12mm}h1{font:22pt serif;margin:0 0 4pt}h2{font:15pt serif;margin:14pt 0 6pt}p{margin:2pt 0}img{width:100%}
table{width:100%;border-collapse:collapse}th,td{text-align:left;vertical-align:top;padding:4pt 0;border-bottom:1px solid #d9d0c3}
.num{text-align:right;padding-left:8pt}.muted{color:#635545}.small{font-size:9pt}.sub{padding-left:12pt}
</style></head><body>${body}</body></html>`;

export const printPage = (body: string) => printAsync({ html: page(body) });

export async function sharePdf(body: string, filename: string) {
  const { uri } = await printToFileAsync({ html: page(body) });
  const target = new File(Paths.cache, filename);
  if (target.exists) target.delete();
  await new File(uri).move(target);
  await shareAsync(target.uri, { mimeType: "application/pdf", dialogTitle: filename });
}
