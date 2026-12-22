package com.masai.service;

import java.time.LocalDateTime;
import java.util.List;

import com.masai.exception.BusException;
import com.masai.exception.UserException;
import com.masai.model.Bus;

/** Module 2 - PROVIDED interface: the fleet (buses as vehicles). */
public interface BusService {
	
//methods you can find inside bus module
	public Bus addBus(Bus bus, String key) throws BusException, UserException;
	
	public Bus updateBus(Bus bus, String key)throws BusException, UserException;
	
	public Bus deleteBus(Integer busId, String key)throws BusException, UserException;
	
	public Bus viewBus(Integer busId, String key)throws BusException, UserException;
	
	public List<Bus> viewBusByType(String busType, String key)throws BusException, UserException;
	
	public List<Bus> viewAllBus(String key)throws BusException, UserException;

	// ---- Module 2 ----

	/** Gives the bus a seat layout template; its seat count is taken from the template. */
	public Bus assignSeatLayout(Integer busId, Integer layoutId, String key) throws BusException, UserException;

	/** Active, compliant buses with no trip clash in [from, to]. */
	public List<Bus> availableBuses(LocalDateTime from, LocalDateTime to, String key) throws BusException, UserException;

}
