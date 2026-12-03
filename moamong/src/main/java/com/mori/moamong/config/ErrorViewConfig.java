
package com.mori.moamong.config;

import org.springframework.boot.webmvc.autoconfigure.error.ErrorViewResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.ModelAndView;

@Configuration
public class ErrorViewConfig {

	@Bean
	public ErrorViewResolver errorViewResolver() {
		return (request, status, model) -> {

			if (status == HttpStatus.NOT_FOUND) {
				return new ModelAndView("error/404", model, status);
			}

			if (status == HttpStatus.INTERNAL_SERVER_ERROR) {
				return new ModelAndView("error/500", model, status);
			}

			return null;
		};
	}
}
