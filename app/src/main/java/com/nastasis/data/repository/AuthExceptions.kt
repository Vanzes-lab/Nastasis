package com.nastasis.data.repository

class EmailAlreadyRegisteredException : Exception("Пользователь с таким email уже зарегистрирован")

class MasterNotAuthorizedException : Exception("Вы не авторизованы как мастер")

class MasterBlockedException : Exception("Ваш аккаунт заблокирован")

class InvalidCredentialsException : Exception("Неправильный логин или пароль")
