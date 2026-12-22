"""
URL configuration for service_locale project.

The `urlpatterns` list routes URLs to views. For more information please see:
    https://docs.djangoproject.com/en/6.1/topics/http/urls/
Examples:
Function views
    1. Add an import:  from my_app import views
    2. Add a URL to urlpatterns:  path('', views.home, name='home')
Class-based views
    1. Add an import:  from other_app.views import Home
    2. Add a URL to urlpatterns:  path('', Home.as_view(), name='home')
Including another URLconf
    1. Import the include() function: from django.urls import include, path
    2. Add a URL to urlpatterns:  path('blog/', include('blog.urls'))
"""
from django.urls import path
from . import views
# from .views import metodi

urlpatterns = [ 
    # Collega metodi per inserire dati nel DB a URL
    path('clienti/', views.inserisci_clienti),
    path('fatture/', views.inserisci_fatture),
    path('letture/', views.inserisci_letture),
    path('utenze/', views.inserisci_utenze),
    path('conteggi/', views.ritorna_righe_presenti),
]
