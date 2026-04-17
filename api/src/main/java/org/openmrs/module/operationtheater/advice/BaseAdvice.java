package org.openmrs.module.operationtheater.advice;

import org.bahmni.module.eventoutbox.EMREvent;
import org.openmrs.api.context.Context;
import org.openmrs.module.operationtheater.events.OTEventPublisher;
import org.springframework.aop.AfterReturningAdvice;

public abstract class BaseAdvice implements AfterReturningAdvice {
	
	private OTEventPublisher otEventPublisher;
	
	protected boolean shouldRaiseEvent(String globalPropertyName) {
		return Boolean.valueOf(Context.getAdministrationService().getGlobalProperty(globalPropertyName));
	}
	
	protected String getUrlPattern(String urlPatternGlobalPropertyName, String defaultUrlPattern) {
		return Context.getAdministrationService().getGlobalProperty(urlPatternGlobalPropertyName, defaultUrlPattern);
	}
	
	protected void notifyEvent(EMREvent<?> event) {
		if (otEventPublisher == null) {
			otEventPublisher = Context.getRegisteredComponent("otEventPublisher", OTEventPublisher.class);
		}
		otEventPublisher.publishEMREvent(event);
	}
}
