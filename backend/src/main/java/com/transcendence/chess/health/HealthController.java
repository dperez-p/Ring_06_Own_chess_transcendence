/* ************************************************************************** */
/*                                                                            */
/*                                                        :::      ::::::::   */
/*   HealthController.java                              :+:      :+:    :+:   */
/*                                                    +:+ +:+         +:+     */
/*   By: dperez-p <dperez-p@student.42malaga.com    +#+  +:+       +#+        */
/*                                                +#+#+#+#+#+   +#+           */
/*   Created: 2026/11/04 11:21:17 by dperez-p          #+#    #+#             */
/*   Updated: 2026/11/04 12:49:27 by dperez-p         ###   ########.fr       */
/*                                                                            */
/* ************************************************************************** */

package com.transcendence.chess.health;

import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// A tiny endpoint used to prove the whole chain works:
// browser -> nginx (HTTPS) -> Spring Boot -> PostgreSQL.
@RestController
@RequestMapping("/api")
public class HealthController
{
	private final JdbcTemplate jdbc;
	// Constructor injection: Spring passes the JdbcTemplate bean in for us.
	public HealthController(JdbcTemplate jdbc)
	{
		this.jdbc = jdbc;
	}

	@GetMapping("/health")
	public Map<String, Object> health() {
		// If this query fails, the database is unreachable and Spring returns a 500.
		Integer one = jdbc.queryForObject("SELECT 1", Integer.class);
		return Map.of(
				"status", "UP",
				"database", one != null && one == 1 ? "UP" : "DOWN");
	}
}
