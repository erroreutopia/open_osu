/*
 * opsu! - 一个开源的osu!客户端
 * 版权所有 (C) 2014-2017 Jeffrey Han
 *
 * opsu!是自由软件：你可以重新分发它并修改它
 * 根据GNU通用公共许可证的条款，由
 * 自由软件基金会，许可证版本3或
 * (根据你的选择)任何更高版本。
 *
 * opsu!的发布是希望它能被使用，
 * 但没有任何保证；甚至没有暗示的保证
 * 适销性或特定用途的适用性。请参见
 * GNU通用公共许可证了解更多信息。
 *
 * 你应该已经收到了一份GNU通用公共许可证
 * 如果没有，请参阅 <http://www.gnu.org/licenses/>。
 */

package itdelatrisu.opsu;

import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.net.URLEncoder;

/**
 * Project-specific constants.
 */
public class OpsuConstants {
	/** 项目特定常量。 */
public class OpsuConstants {
	/** 项目名称。 */
	public static final String PROJECT_NAME = "opsu!";

	/** 项目作者。 */
	public static final String PROJECT_AUTHOR = "@itdelatrisu";

	/** 网站地址。 */
	public static final URI WEBSITE_URI = URI.create("https://itdelatrisu.github.io/opsu/");

	/** 仓库地址。 */
	public static final URI REPOSITORY_URI = URI.create("https://github.com/itdelatrisu/opsu");

	/** 致谢地址。 */
	public static final URI CREDITS_URI = URI.create("https://github.com/itdelatrisu/opsu/blob/master/CREDITS.md");

	/** 问题报告地址。 */
	public static final String ISSUES_URL = "https://github.com/itdelatrisu/opsu/issues/new?title=%s&body=%s";

	/** 包含最新版本文件的地址。 */
	public static final String VERSION_REMOTE = "https://raw.githubusercontent.com/itdelatrisu/opsu/gh-pages/version";

	/** 更新日志地址。 */
	private static final String CHANGELOG_URL = "https://github.com/itdelatrisu/opsu/releases/tag/%s";

	/** 返回给定版本的更新日志URI。 */
	public static URI getChangelogURI(String version) {
		try {
			return URI.create(String.format(CHANGELOG_URL, URLEncoder.encode(version, "UTF-8")));
		} catch (UnsupportedEncodingException e) {
			return WEBSITE_URI;  // 如果编码失败，返回网站地址
		}
	}

	// 这个类不应该被实例化。
	private OpsuConstants() {}
}
