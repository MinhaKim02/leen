-- 채널 프로필 사진. 후보를 비교할 때 누가 누군지 한눈에 알아보게 하려고 추가
alter table creator_account add column thumbnail_url varchar(300);
