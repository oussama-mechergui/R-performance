@echo off
cd /d "C:\Users\aa\Desktop\R-performance\AI"
python -m venv venv
call venv\Scripts\activate
python -m pip install -r requirements.txt
echo Installation terminee!
pause