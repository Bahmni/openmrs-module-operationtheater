package org.openmrs.module.operationtheater.advice;

import org.bahmni.module.eventoutbox.EMREvent;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.openmrs.api.AdministrationService;
import org.openmrs.api.context.Context;
import org.openmrs.module.operationtheater.api.model.SurgicalAppointment;
import org.openmrs.module.operationtheater.events.OTEventPublisher;
import org.powermock.core.classloader.annotations.PrepareForTest;
import org.powermock.modules.junit4.PowerMockRunner;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.mockito.Matchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.powermock.api.mockito.PowerMockito.mockStatic;
import static org.powermock.api.mockito.PowerMockito.when;

@RunWith(PowerMockRunner.class)
@PrepareForTest({ Context.class })
public class SurgicalAppointmentAdviceTest {
	
	private static final String URL_PATTERN = "eventoutbox.event.urlPatternForSurgicalAppointment";
	
	private static final String EVENTS_FOR_SURGICAL_APPOINTMENT_CHANGE = "eventoutbox.publish.eventsForSurgicalAppointmentChange";
	
	private static final String UUID = "5631b434-78aa-102b-91a0-001e378eb17e";
	
	private static final String DEFAULT_SURGICAL_APPOINTMENT_URL_PATTERN = "/openmrs/ws/rest/v1/surgicalAppointment/{uuid}?v=full";
	
	@Mock
	private SurgicalAppointment surgicalAppointment;
	
	@Mock
	private AdministrationService administrationService;
	
	@Mock
	private OTEventPublisher otEventPublisher;
	
	private SurgicalAppointmentAdvice surgicalAppointmentAdvice;
	
	@Before
	public void setUp() throws Exception {
		mockStatic(Context.class);
		when(Context.getAdministrationService()).thenReturn(administrationService);
		when(Context.getRegisteredComponent("otEventPublisher", OTEventPublisher.class)).thenReturn(otEventPublisher);
		
		when(surgicalAppointment.getUuid()).thenReturn(UUID);
		when(administrationService.getGlobalProperty(EVENTS_FOR_SURGICAL_APPOINTMENT_CHANGE)).thenReturn("true");
		when(administrationService.getGlobalProperty(URL_PATTERN, DEFAULT_SURGICAL_APPOINTMENT_URL_PATTERN))
		        .thenReturn(DEFAULT_SURGICAL_APPOINTMENT_URL_PATTERN);
		
		surgicalAppointmentAdvice = new SurgicalAppointmentAdvice();
	}
	
	@Test
	public void shouldRaiseSurgicalAppointmentChangeEventToEventRecordsTable() throws Throwable {
		
		surgicalAppointmentAdvice.afterReturning(surgicalAppointment, this.getClass().getMethod("save"), null, null);
		
		ArgumentCaptor<EMREvent> captor = ArgumentCaptor.forClass(EMREvent.class);
		verify(otEventPublisher, times(1)).publishEMREvent(captor.capture());
		EMREvent<?> published = captor.getValue();
		assertEquals("surgicalappointment", published.getCategory());
		assertEquals("Surgical Appointment", published.getTitle());
		assertEquals(String.format("/openmrs/ws/rest/v1/surgicalAppointment/%s?v=full", UUID), published.getContent());
		assertEquals(surgicalAppointment, published.getEntity());
		verify(administrationService, times(1)).getGlobalProperty(EVENTS_FOR_SURGICAL_APPOINTMENT_CHANGE);
		verify(administrationService, times(1)).getGlobalProperty(URL_PATTERN, DEFAULT_SURGICAL_APPOINTMENT_URL_PATTERN);
	}
	
	@Test
	public void shouldRaiseSurgicalAppointmentChangeEventToEventRecordsTableWithCustomUrlPattern() throws Throwable {
		when(administrationService.getGlobalProperty(URL_PATTERN, DEFAULT_SURGICAL_APPOINTMENT_URL_PATTERN))
		        .thenReturn("/openmrs/ws/{uuid}");
		
		surgicalAppointmentAdvice.afterReturning(surgicalAppointment, this.getClass().getMethod("save"), null, null);
		
		ArgumentCaptor<EMREvent> captor = ArgumentCaptor.forClass(EMREvent.class);
		verify(otEventPublisher, times(1)).publishEMREvent(captor.capture());
		EMREvent<?> published = captor.getValue();
		assertEquals(String.format("/openmrs/ws/%s", UUID), published.getContent());
		verify(administrationService, times(1)).getGlobalProperty(EVENTS_FOR_SURGICAL_APPOINTMENT_CHANGE);
		verify(administrationService, times(1)).getGlobalProperty(URL_PATTERN, DEFAULT_SURGICAL_APPOINTMENT_URL_PATTERN);
	}
	
	@Test
	public void shouldNotRaiseEventToEventRecordTableIfGlobalPropertyIsDisabled() throws Throwable {
		when(administrationService.getGlobalProperty(EVENTS_FOR_SURGICAL_APPOINTMENT_CHANGE)).thenReturn("false");
		
		surgicalAppointmentAdvice.afterReturning(surgicalAppointment, this.getClass().getMethod("save"), null, null);
		
		verify(otEventPublisher, never()).publishEMREvent(any());
		verify(administrationService, times(1)).getGlobalProperty(EVENTS_FOR_SURGICAL_APPOINTMENT_CHANGE);
		verify(administrationService, never()).getGlobalProperty(URL_PATTERN, DEFAULT_SURGICAL_APPOINTMENT_URL_PATTERN);
	}
	
	@Test
	public void shouldNotRaiseEventToEventRecordTableIfMethodNameIsNotSave() throws Throwable {
		surgicalAppointmentAdvice.afterReturning(surgicalAppointment, this.getClass().getMethod("temp"), null, null);
		
		verify(otEventPublisher, never()).publishEMREvent(any());
		verify(administrationService, times(1)).getGlobalProperty(EVENTS_FOR_SURGICAL_APPOINTMENT_CHANGE);
		verify(administrationService, never()).getGlobalProperty(URL_PATTERN, DEFAULT_SURGICAL_APPOINTMENT_URL_PATTERN);
	}
	
	// As Mockito can't mock reflection methods, we need these 2 empty methods
	public void save() {
	}
	
	public void temp() {
	}
}
