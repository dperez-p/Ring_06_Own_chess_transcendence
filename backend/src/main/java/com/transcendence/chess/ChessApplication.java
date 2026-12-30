/* ************************************************************************** */
/*                                                                            */
/*                                                        :::      ::::::::   */
/*   ChessApplication.java                              :+:      :+:    :+:   */
/*                                                    +:+ +:+         +:+     */
/*   By: dperez-p <dperez-p@student.42malaga.com    +#+  +:+       +#+        */
/*                                                +#+#+#+#+#+   +#+           */
/*   Created: 2026/11/04 12:08:02 by dperez-p          #+#    #+#             */
/*   Updated: 2026/11/04 12:08:28 by dperez-p         ###   ########.fr       */
/*                                                                            */
/* ************************************************************************** */

package com.transcendence.chess;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// @SpringBootApplication = configuration + component scan + auto-configuration.
// Spring scans this package and every sub-package, so new modules
// (auth, user, game, chat...) just need to live under com.transcendence.chess.
@SpringBootApplication
public class ChessApplication {

	public static void main(String[] args)
	{
		SpringApplication.run(ChessApplication.class, args);
	}
}
