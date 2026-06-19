package com.pricewise.bus

import org.springframework.data.jpa.repository.JpaRepository

interface BusRepository : JpaRepository<BusTicket, Long>
