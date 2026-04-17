package org.openmrs.module.operationtheater.events;

import org.bahmni.module.eventoutbox.EMREvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ApplicationEventPublisherAware;
import org.springframework.stereotype.Component;

@Component("otEventPublisher")
public class OTEventPublisher implements ApplicationEventPublisherAware {
	
	private ApplicationEventPublisher applicationEventPublisher;
	
	@Override
	public void setApplicationEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
		this.applicationEventPublisher = applicationEventPublisher;
	}
	
	public void publishEMREvent(EMREvent<?> emrEvent) {
		applicationEventPublisher.publishEvent(emrEvent);
	}
}
