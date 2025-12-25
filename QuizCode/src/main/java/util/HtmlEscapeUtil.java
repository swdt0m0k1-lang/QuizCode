package util;

public class HtmlEscapeUtil {

	/** HTMLエスケープ + インデント補正をまとめて実行 */
	public static String escapeAndNormalize(String code) {
		if (code == null)
			return "";

		// インデント補正
		String normalized = normalizeIndent(code);

		// HTMLエスケープ
		return normalized
				.replace("&", "&amp;")
				.replace("<", "&lt;")
				.replace(">", "&gt;")
				.replace("\"", "&quot;")
				.replace("'", "&#39;");
	}

	/** コードのインデントを揃える */
	private static String normalizeIndent(String code) {
		String[] lines = code.split("\n");

		// 最初の空白行は削除
		int start = 0;
		while (start < lines.length && lines[start].trim().isEmpty()) {
			start++;
		}

		// 最小インデント幅を計算
		int minIndent = Integer.MAX_VALUE;
		for (int i = start; i < lines.length; i++) {
			String line = lines[i];
			if (line.trim().isEmpty())
				continue;
			int indent = line.indexOf(line.trim());
			if (indent < minIndent)
				minIndent = indent;
		}

		// 各行から最小インデントを削除
		StringBuilder sb = new StringBuilder();
		for (int i = start; i < lines.length; i++) {
			String line = lines[i];
			if (line.length() >= minIndent) {
				sb.append(line.substring(minIndent));
			} else {
				sb.append(line);
			}
			sb.append("\n");
		}

		return sb.toString().trim();
	}
}
