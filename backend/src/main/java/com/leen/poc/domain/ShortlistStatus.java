package com.leen.poc.domain;

// 후보 한 명이 지나가는 단계. 담기 → 연락 → 조건 확인 중 → 확정 (또는 제외)
public enum ShortlistStatus { SAVED, CONTACTED, NEGOTIATING, CONFIRMED, DROPPED }
