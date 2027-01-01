package com.masai.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.masai.model.ComplaintStatus;
import com.masai.model.ComplaintTicket;

/** Module 5 */
public interface ComplaintRepo extends JpaRepository<ComplaintTicket, Integer> {

	List<ComplaintTicket> findByUserIdOrderByCreatedAtDescTicketIdDesc(Integer userId);

	List<ComplaintTicket> findByStatusOrderByCreatedAtDescTicketIdDesc(ComplaintStatus status);

	List<ComplaintTicket> findAllByOrderByCreatedAtDescTicketIdDesc();

	long countByStatusIn(List<ComplaintStatus> statuses);
}
