package cn.coreqi.snakerflow.api.impl;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;
import cn.coreqi.snakerflow.api.INoGenerator;
import cn.coreqi.snakerflow.domain.model.ProcessModel;

/**
 * 默认的流程实例编号生成器
 * 编号生成规则为:yyyyMMdd-HH:mm:ss-SSS-random
 * @author yuqs
 * @since 1.0
 */
public class DefaultNoGenerator implements INoGenerator {
	private static final DateTimeFormatter SNAPSHOT_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd-HH:mm:ss-SSS");
	public String generate(ProcessModel model) {
		String time = LocalDateTime.now().format(SNAPSHOT_TIME_FORMATTER);
		Random random = new Random();
		return time + "-" + random.nextInt(1000);
	}
}
