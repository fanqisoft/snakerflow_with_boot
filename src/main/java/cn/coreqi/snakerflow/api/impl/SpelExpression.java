package cn.coreqi.snakerflow.api.impl;

import java.util.Map;
import java.util.Map.Entry;
import cn.coreqi.snakerflow.api.Expression;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.expression.BeanFactoryResolver;
import org.springframework.context.expression.MapAccessor;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.common.TemplateParserContext;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;

/**
 * Spring el表达式解析器
 * 支持 ${...} 模板语法，并允许直接引用流程变量（如 ${content}）或以 #name 形式引用。
 * @author yuqs
 * @since 1.2.2
 */
public class SpelExpression implements Expression, ApplicationContextAware {
	private final ExpressionParser parser = new SpelExpressionParser();
	private final TemplateParserContext templateContext = new TemplateParserContext("${", "}");
	private ApplicationContext applicationContext;
	
	public <T> T eval(Class<T> T, String expr, Map<String, Object> args) {
		if (expr == null) {
			return null;
		}
		StandardEvaluationContext context = new StandardEvaluationContext(args);
		context.addPropertyAccessor(new MapAccessor());
		if (applicationContext != null) {
			context.setBeanResolver(new BeanFactoryResolver(applicationContext));
		}
		if (args != null) {
			for(Entry<String, Object> entry : args.entrySet()) {
				context.setVariable(entry.getKey(), entry.getValue());
			}
		}
		if (expr.contains("${")) {
			return parser.parseExpression(expr, templateContext).getValue(context, T);
		}
		return parser.parseExpression(expr).getValue(context, T);
	}

	public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
		this.applicationContext = applicationContext;
	}
}
