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
import org.openmrs.module.operationtheater.api.model.SurgicalBlock;
import org.openmrs.module.operationtheater.events.OTEventPublisher;
import org.powermock.core.classloader.annotations.PrepareForTest;
import org.powermock.modules.junit4.PowerMockRunner;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.powermock.api.mockito.PowerMockito.mockStatic;
import static org.powermock.api.mockito.PowerMockito.when;

@RunWith(PowerMockRunner.class)
@PrepareForTest({ Context.class })
public class SurgicalBlockAdviceTest {
	
	private static final String URL_PATTERN = "eventoutbox.event.urlPatternForSurgicalBlock";
	
	private static final String EVENTS_FOR_SURGICAL_BLOCK_CHANGE = "eventoutbox.publish.eventsForSurgicalBlockChange";
	
	private static final String UUID = "5631b434-78aa-102b-91a0-001e378eb17e";
	
	private static final String DEFAULT_SURGICAL_BLOCK_URL_PATTERN = "/openmrs/ws/rest/v1/surgicalBlock/{uuid}?v=full";
	
	@Mock
	private SurgicalBlock surgicalBlock;
	
	@Mock
	private AdministrationService administrationService;
	
	@Mock
	private OTEventPublisher otEventPublisher;
	
	private SurgicalBlockAdvice surgicalBlockAdvice;
	
	@Before
	public void setUp() throws Exception {
		mockStatic(Context.class);
		when(Context.getAdministrationService()).thenReturn(administrationService);
		when(Context.getRegisteredComponent("otEventPublisher", OTEventPublisher.class)).thenReturn(otEventPublisher);
		
		when(surgicalBlock.getUuid()).thenReturn(UUID);
		when(administrationService.getGlobalProperty(EVENTS_FOR_SURGICAL_BLOCK_CHANGE)).thenReturn("true");
		when(administrationService.getGlobalProperty(URL_PATTERN, DEFAULT_SURGICAL_BLOCK_URL_PATTERN))
		        .thenReturn(DEFAULT_SURGICAL_BLOCK_URL_PATTERN);
		
		surgicalBlockAdvice = new SurgicalBlockAdvice();
	}
	
	@Test
	public void shouldRaiseSurgicalBlockChangeEventToEventRecordsTable() throws Throwable {
		
		surgicalBlockAdvice.afterReturning(surgicalBlock, this.getClass().getMethod("save"), null, null);
		
		ArgumentCaptor<EMREvent> captor = ArgumentCaptor.forClass(EMREvent.class);
		verify(otEventPublisher, times(1)).publishEMREvent(captor.capture());
		EMREvent<?> published = captor.getValue();
		assertEquals("surgicalblock", published.getCategory());
		assertEquals("Surgical Block", published.getTitle());
		assertEquals(String.format("/openmrs/ws/rest/v1/surgicalBlock/%s?v=full", UUID), published.getContent());
		assertEquals(surgicalBlock, published.getEntity());
		verify(administrationService, times(1)).getGlobalProperty(EVENTS_FOR_SURGICAL_BLOCK_CHANGE);
		verify(administrationService, times(1)).getGlobalProperty(URL_PATTERN, DEFAULT_SURGICAL_BLOCK_URL_PATTERN);
	}
	
	@Test
	public void shouldRaiseSurgicalAppointmentEventAlongWithSurgicalBlockChanges() throws Throwable {
		SurgicalAppointment surgicalAppointment1 = mock(SurgicalAppointment.class);
		SurgicalAppointment surgicalAppointment2 = mock(SurgicalAppointment.class);
		
		Set<SurgicalAppointment> surgicalAppointments = new HashSet<>(
		        Arrays.asList(surgicalAppointment1, surgicalAppointment2));
		Method saveMethod = this.getClass().getMethod("save");
		
		String appointmentUuid1 = "appt-uuid-1";
		String appointmentUuid2 = "appt-uuid-2";
		when(surgicalAppointment1.getUuid()).thenReturn(appointmentUuid1);
		when(surgicalAppointment2.getUuid()).thenReturn(appointmentUuid2);
		when(surgicalBlock.getSurgicalAppointments()).thenReturn(surgicalAppointments);
		
		// Mock appointment event property for nested calls
		when(administrationService.getGlobalProperty("eventoutbox.publish.eventsForSurgicalAppointmentChange"))
		        .thenReturn("true");
		when(administrationService.getGlobalProperty("eventoutbox.event.urlPatternForSurgicalAppointment",
		    "/openmrs/ws/rest/v1/surgicalAppointment/{uuid}?v=full"))
		            .thenReturn("/openmrs/ws/rest/v1/surgicalAppointment/{uuid}?v=full");
		
		surgicalBlockAdvice.afterReturning(surgicalBlock, saveMethod, null, null);
		
		// Should be called 3 times: 1 for surgical block + 2 for appointments
		ArgumentCaptor<EMREvent> captor = ArgumentCaptor.forClass(EMREvent.class);
		verify(otEventPublisher, times(3)).publishEMREvent(captor.capture());
		verify(administrationService, times(1)).getGlobalProperty(EVENTS_FOR_SURGICAL_BLOCK_CHANGE);
		verify(administrationService, times(1)).getGlobalProperty(URL_PATTERN, DEFAULT_SURGICAL_BLOCK_URL_PATTERN);
	}
	
	@Test
	public void shouldRaiseSurgicalBlockChangeEventToEventRecordsTableWithCustomUrlPattern() throws Throwable {
		when(administrationService.getGlobalProperty(URL_PATTERN, DEFAULT_SURGICAL_BLOCK_URL_PATTERN))
		        .thenReturn("/openmrs/ws/{uuid}");
		
		surgicalBlockAdvice.afterReturning(surgicalBlock, this.getClass().getMethod("save"), null, null);
		
		ArgumentCaptor<EMREvent> captor = ArgumentCaptor.forClass(EMREvent.class);
		verify(otEventPublisher, times(1)).publishEMREvent(captor.capture());
		EMREvent<?> published = captor.getValue();
		assertEquals(String.format("/openmrs/ws/%s", UUID), published.getContent());
		verify(administrationService, times(1)).getGlobalProperty(EVENTS_FOR_SURGICAL_BLOCK_CHANGE);
		verify(administrationService, times(1)).getGlobalProperty(URL_PATTERN, DEFAULT_SURGICAL_BLOCK_URL_PATTERN);
	}
	
	@Test
	public void shouldNotRaiseEventToEventRecordTableIfGlobalPropertyIsDisabled() throws Throwable {
		when(administrationService.getGlobalProperty(EVENTS_FOR_SURGICAL_BLOCK_CHANGE)).thenReturn("false");
		
		surgicalBlockAdvice.afterReturning(surgicalBlock, this.getClass().getMethod("save"), null, null);
		
		verify(otEventPublisher, times(0)).publishEMREvent(any());
		verify(administrationService, times(1)).getGlobalProperty(EVENTS_FOR_SURGICAL_BLOCK_CHANGE);
		verify(administrationService, times(0)).getGlobalProperty(URL_PATTERN, DEFAULT_SURGICAL_BLOCK_URL_PATTERN);
	}
	
	@Test
	public void shouldNotRaiseEventToEventRecordTableIfMethodNameIsNotSave() throws Throwable {
		surgicalBlockAdvice.afterReturning(surgicalBlock, this.getClass().getMethod("temp"), null, null);
		
		verify(otEventPublisher, times(0)).publishEMREvent(any());
		verify(administrationService, times(1)).getGlobalProperty(EVENTS_FOR_SURGICAL_BLOCK_CHANGE);
		verify(administrationService, times(0)).getGlobalProperty(URL_PATTERN, DEFAULT_SURGICAL_BLOCK_URL_PATTERN);
	}
	
	// As Mockito can't mock reflection methods, we need these 2 empty methods
	public void save() {
	}
	
	public void temp() {
	}
}
